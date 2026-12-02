package uz.kapitalbank.allocation.service;

import io.jmix.audit.EntityLog;
import io.jmix.core.DataManager;
import io.jmix.core.Messages;
import io.jmix.core.SaveContext;
import io.jmix.core.TimeSource;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import uz.kapitalbank.allocation.entity.AllocObject;
import uz.kapitalbank.allocation.entity.FillMode;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.integration.DataSourceCatalog;
import uz.kapitalbank.allocation.integration.SqlQuery;
import uz.kapitalbank.allocation.integration.SqlQueryException;
import uz.kapitalbank.allocation.integration.SqlQueryResult;
import uz.kapitalbank.allocation.integration.SqlQueryRunner;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Synchronizes objects of an automatic group with the rows returned by its load query,
 * which runs in the StarRocks DWH.
 */
@Service
public class ObjectGroupLoader {

    public static final int PREVIEW_ROWS = 100;
    static final String STATUS_SUCCESS = "SUCCESS";
    static final String STATUS_FAILED = "FAILED";

    private static final String CODE_COLUMN = "object_code";
    private static final String NAME_COLUMN = "object_name";
    private static final int ISO_DATE_LENGTH = 10;

    private final SqlQueryRunner sqlQueryRunner;
    private final DataManager dataManager;
    private final TimeSource timeSource;
    private final Messages messages;
    private final EntityLog entityLog;

    public ObjectGroupLoader(SqlQueryRunner sqlQueryRunner, DataManager dataManager, TimeSource timeSource,
                             Messages messages, EntityLog entityLog) {
        this.entityLog = entityLog;
        this.sqlQueryRunner = sqlQueryRunner;
        this.dataManager = dataManager;
        this.timeSource = timeSource;
        this.messages = messages;
    }

    /**
     * Runs the load query and reports what would change, without saving anything.
     *
     * @throws SqlQueryException     when the query fails or lacks the mandatory columns
     * @throws IllegalStateException when the group is not automatic
     */
    public ObjectLoadResult preview(ObjectGroup group, String loadSql) {
        requireAutoGroup(group);
        return sync(group, loadSql, SqlQuery.CHECK_TIMEOUT, false);
    }

    /**
     * Applies the load query to the group: creates new objects, closes missing ones, updates changed ones
     * and reopens returned ones. The changes are not written to the entity log.
     *
     * @throws SqlQueryException     when the query fails or lacks the mandatory columns
     * @throws IllegalStateException when the group is not automatic
     */
    public ObjectLoadResult load(ObjectGroup group) {
        ObjectGroup reloaded = dataManager.load(ObjectGroup.class).id(group.getId()).one();
        requireAutoGroup(reloaded);
        entityLog.processLoggingForCurrentThread(false);
        try {
            ObjectLoadResult result = sync(reloaded, reloaded.getLoadSql(), SqlQuery.RUN_TIMEOUT, true);
            markSync(reloaded, STATUS_SUCCESS);
            return result;
        } catch (RuntimeException e) {
            markSync(reloaded, STATUS_FAILED);
            throw e;
        } finally {
            entityLog.processLoggingForCurrentThread(true);
        }
    }

    private void requireAutoGroup(ObjectGroup group) {
        if (group.getFillMode() != FillMode.AUTO) {
            throw new IllegalStateException(message("notAutoGroup"));
        }
    }

    private ObjectLoadResult sync(ObjectGroup group, String loadSql, Duration timeout, boolean apply) {
        SqlQueryResult result = sqlQueryRunner.run(
                new SqlQuery(DataSourceCatalog.STARROCKS_SOURCE, loadSql, Map.of(), timeout, 0));
        requireMandatoryColumns(result);
        LocalDate today = timeSource.now().toLocalDate();
        Map<String, AllocObject> existing = loadGroupObjects(group);
        Counters counters = new Counters();
        List<ObjectLoadResult.PreviewRow> preview = new ArrayList<>();
        List<Object> toSave = new ArrayList<>();
        Set<String> seenCodes = new HashSet<>();

        for (Map<String, Object> row : result.rows()) {
            String code = text(row.get(CODE_COLUMN));
            String name = text(row.get(NAME_COLUMN));
            boolean duplicate = StringUtils.hasText(code) && !seenCodes.add(code);
            AllocObject object = existing.get(code);
            SourceRow source = duplicate ? null : parse(row, code, name);
            String error = duplicate ? "duplicateCode" : rowError(source, object, today);
            if (source == null || error != null) {
                counters.errors++;
                addPreview(preview, ObjectLoadAction.ERROR, code, name, message(error == null ? "invalidDate" : error));
            } else if (object == null) {
                AllocObject created = dataManager.create(AllocObject.class);
                created.setObjectGroup(group);
                created.setObjectCode(source.code());
                created.setShortName(source.shortName());
                created.setDescription(source.description());
                source.applyTo(created, today);
                toSave.add(created);
                counters.created++;
                addPreview(preview, ObjectLoadAction.CREATE, code, name, null);
            } else if (isClosed(object, today) && !source.endsBefore(today)) {
                source.applyTo(object, object.getStartDate());
                toSave.add(object);
                counters.reopened++;
                addPreview(preview, ObjectLoadAction.REOPEN, code, name, null);
            } else if (source.differsFrom(object)) {
                source.applyTo(object, object.getStartDate());
                toSave.add(object);
                counters.updated++;
                addPreview(preview, ObjectLoadAction.UPDATE, code, name, null);
            }
        }
        for (AllocObject object : existing.values()) {
            if (!seenCodes.contains(object.getObjectCode()) && !isClosed(object, today)) {
                LocalDate closeDate = today.minusDays(1);
                object.setEndDate(closeDate.isBefore(object.getStartDate()) ? object.getStartDate() : closeDate);
                toSave.add(object);
                counters.closed++;
                addPreview(preview, ObjectLoadAction.CLOSE, object.getObjectCode(), object.getObjectName(), null);
            }
        }
        if (apply && !toSave.isEmpty()) {
            dataManager.save(new SaveContext().saving(toSave));
        }
        return new ObjectLoadResult(result.rows().size(), counters.created, counters.updated, counters.closed,
                counters.reopened, counters.errors, preview, result.executedSql());
    }

    private void requireMandatoryColumns(SqlQueryResult result) {
        List<String> missing = Stream.of(CODE_COLUMN, NAME_COLUMN)
                .filter(column -> !result.columns().contains(column))
                .toList();
        if (!missing.isEmpty()) {
            throw new SqlQueryException(
                    messages.formatMessage(ObjectGroupLoader.class, "missingColumns", String.join(", ", missing)));
        }
    }

    @Nullable
    private static SourceRow parse(Map<String, Object> row, @Nullable String code, @Nullable String name) {
        try {
            return new SourceRow(code, name, text(row.get("object_short_name")), date(row.get("start_date")),
                    date(row.get("end_date")), text(row.get("description")));
        } catch (DateTimeException e) {
            return null;
        }
    }

    @Nullable
    private static String rowError(@Nullable SourceRow source, @Nullable AllocObject object, LocalDate today) {
        if (source == null) {
            return null;
        }
        if (!StringUtils.hasText(source.code()) || !StringUtils.hasText(source.name())) {
            return "emptyCodeOrName";
        }
        if (source.exceedsColumnLengths()) {
            return "valueTooLong";
        }
        LocalDate defaultStart = object == null ? today : object.getStartDate();
        if (source.endsBefore(source.startDate() != null ? source.startDate() : defaultStart)) {
            return "endBeforeStart";
        }
        return null;
    }

    private Map<String, AllocObject> loadGroupObjects(ObjectGroup group) {
        return dataManager.load(AllocObject.class)
                .query("select e from AllocObject e where e.objectGroup = :group")
                .parameter("group", group)
                .list()
                .stream()
                .collect(Collectors.toMap(AllocObject::getObjectCode, Function.identity()));
    }

    private void markSync(ObjectGroup group, String status) {
        group.setLastSyncAt(timeSource.now().toLocalDateTime());
        group.setLastSyncStatus(status);
        dataManager.saveWithoutReload(group);
    }

    private String message(String key) {
        return messages.getMessage(ObjectGroupLoader.class, key);
    }

    private static boolean isClosed(AllocObject object, LocalDate today) {
        return object.getEndDate() != null && object.getEndDate().isBefore(today);
    }

    private static void addPreview(List<ObjectLoadResult.PreviewRow> preview, ObjectLoadAction action,
                                   @Nullable String code, @Nullable String name, @Nullable String message) {
        if (preview.size() < PREVIEW_ROWS) {
            preview.add(new ObjectLoadResult.PreviewRow(action, code, name, message));
        }
    }

    @Nullable
    private static String text(@Nullable Object value) {
        return value == null ? null : value.toString().trim();
    }

    @Nullable
    private static LocalDate date(@Nullable Object value) {
        return switch (value) {
            case null -> null;
            case LocalDate localDate -> localDate;
            case Date sqlDate -> sqlDate.toLocalDate();
            case Timestamp timestamp -> timestamp.toLocalDateTime().toLocalDate();
            case LocalDateTime localDateTime -> localDateTime.toLocalDate();
            case OffsetDateTime offsetDateTime -> offsetDateTime.toLocalDate();
            default -> parseIsoDate(value.toString().trim());
        };
    }

    @Nullable
    private static LocalDate parseIsoDate(String value) {
        if (value.isEmpty()) {
            return null;
        }
        return LocalDate.parse(value.length() > ISO_DATE_LENGTH ? value.substring(0, ISO_DATE_LENGTH) : value);
    }

    private static final class Counters {
        int created;
        int updated;
        int closed;
        int reopened;
        int errors;
    }

    private record SourceRow(@Nullable String code, @Nullable String name, @Nullable String shortName, @Nullable LocalDate startDate,
                             @Nullable LocalDate endDate, @Nullable String description) {

        void applyTo(AllocObject object, LocalDate defaultStart) {
            object.setObjectName(name);
            if (!StringUtils.hasText(object.getShortName())) {
                object.setShortName(shortName);
            }
            if (!StringUtils.hasText(object.getDescription())) {
                object.setDescription(description);
            }
            object.setStartDate(startDate != null ? startDate : defaultStart);
            object.setEndDate(endDate);
        }

        boolean differsFrom(AllocObject object) {
            return !Objects.equals(name, object.getObjectName())
                    || startDate != null && !startDate.equals(object.getStartDate())
                    || !Objects.equals(endDate, object.getEndDate());
        }

        boolean endsBefore(LocalDate date) {
            return endDate != null && endDate.isBefore(date);
        }

        boolean exceedsColumnLengths() {
            return code.length() > AllocObject.OBJECT_CODE_LENGTH
                    || name.length() > AllocObject.OBJECT_NAME_LENGTH
                    || shortName != null && shortName.length() > AllocObject.SHORT_NAME_LENGTH
                    || description != null && description.length() > AllocObject.DESCRIPTION_LENGTH;
        }
    }
}
