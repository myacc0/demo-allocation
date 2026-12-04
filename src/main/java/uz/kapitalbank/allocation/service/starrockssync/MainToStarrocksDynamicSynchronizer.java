package uz.kapitalbank.allocation.service.starrockssync;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import uz.kapitalbank.allocation.dto.SyncResult;
import uz.kapitalbank.allocation.entity.starrockssync.TableColConfig;
import uz.kapitalbank.allocation.entity.starrockssync.TableSynchronizer;

@Service
public class MainToStarrocksDynamicSynchronizer extends DynamicTableSynchronizer {
    private static final Logger log = LoggerFactory.getLogger(MainToStarrocksDynamicSynchronizer.class);

    public MainToStarrocksDynamicSynchronizer(StarrocksSyncService starrocksSyncService) {
        super(starrocksSyncService);
    }

    @Override
    public SyncResult sync(TableSynchronizer t) {
        TableColConfig cfg = parseTableColConfig(t);

        int deleted = deleteMissingInTarget(
                starrocksSyncService.getMainStoreJdbcTemplate(),
                starrocksSyncService.getStarrocksStoreJdbcTemplate(),
                t, cfg.getColumns(), false);

        String columnsString = provideTableColumnsString(cfg.getColumns());
        SyncResult result = starrocksSyncService.copyToStarrocks(
                t.getTargetTableName(), columnsString, provideTableColumnTypes(cfg.getColumns()),
                "SELECT " + columnsString + " FROM " + t.getSourceTableName(),
                (rs, rowNum) -> provideTableRow(rs, cfg.getColumns()), t.getBatchSize());
        log.info("{} main -> starrocks: {}, deleted: {}", t.getSourceTableName(), result, deleted);
        return result;
    }

}
