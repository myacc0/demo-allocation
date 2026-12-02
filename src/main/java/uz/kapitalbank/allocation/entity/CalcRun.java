package uz.kapitalbank.allocation.entity;

import io.jmix.core.entity.annotation.JmixGeneratedValue;
import io.jmix.core.metamodel.annotation.InstanceName;
import io.jmix.core.metamodel.annotation.JmixEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@JmixEntity
@Table(schema = "alloc", name = "CALC_RUN", indexes = {
        @Index(name = "IDX_CALC_RUN_MODEL_ID", columnList = "MODEL_ID"),
        @Index(name = "IDX_CALC_RUN_METRIC_ID", columnList = "METRIC_ID"),
        @Index(name = "IDX_CALC_RUN_SYS_CODE", columnList = "SYS_CODE", unique = true),
        @Index(name = "IDX_CALC_RUN_OBJECT_GROUP_ID", columnList = "OBJECT_GROUP_ID"),
        @Index(name = "IDX_CALC_RUN_STATUS", columnList = "STATUS, QUEUED_AT")
})
@Entity
public class CalcRun implements HasSysCode {
    @JmixGeneratedValue
    @Column(name = "ID", nullable = false)
    @Id
    private UUID id;

    @Version
    @Column(name = "VERSION", nullable = false)
    private Integer version;

    @InstanceName
    @Column(name = "SYS_CODE", nullable = false, length = 20)
    private String sysCode;

    @Column(name = "RUN_KIND", nullable = false, length = 16)
    private String runKind;

    @JoinColumn(name = "OBJECT_GROUP_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private ObjectGroup objectGroup;

    @JoinColumn(name = "METRIC_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private Metric metric;

    @JoinColumn(name = "MODEL_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private AllocModel model;

    @Column(name = "IS_TEST", nullable = false)
    private Boolean test = false;

    @Column(name = "PERIOD_START")
    private LocalDate periodStart;

    @Column(name = "PERIOD_END")
    private LocalDate periodEnd;

    @Column(name = "STATUS", nullable = false, length = 16)
    private String status;

    @Column(name = "TRIGGER_TYPE", nullable = false, length = 16)
    private String triggerType;

    @Column(name = "STARTED_BY", nullable = false, length = 100)
    private String startedBy;

    @Column(name = "QUEUED_AT", nullable = false)
    private OffsetDateTime queuedAt;

    @Column(name = "STARTED_AT")
    private OffsetDateTime startedAt;

    @Column(name = "FINISHED_AT")
    private OffsetDateTime finishedAt;

    @Column(name = "ROWS_TOTAL")
    private Long rowsTotal;

    @Column(name = "ROWS_NEW")
    private Long rowsNew;

    @Column(name = "ROWS_UPDATED")
    private Long rowsUpdated;

    @Column(name = "ROWS_CLOSED")
    private Long rowsClosed;

    @Column(name = "ROWS_ERROR")
    private Long rowsError;

    @Lob
    @Column(name = "EXECUTED_SQL")
    private String executedSql;

    @Lob
    @Column(name = "ERROR_TEXT")
    private String errorText;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    @Override
    public String getSysCode() {
        return sysCode;
    }

    @Override
    public void setSysCode(String sysCode) {
        this.sysCode = sysCode;
    }

    public RunKind getRunKind() {
        return runKind == null ? null : RunKind.fromId(runKind);
    }

    public void setRunKind(RunKind runKind) {
        this.runKind = runKind == null ? null : runKind.getId();
    }

    public ObjectGroup getObjectGroup() {
        return objectGroup;
    }

    public void setObjectGroup(ObjectGroup objectGroup) {
        this.objectGroup = objectGroup;
    }

    public Boolean getTest() {
        return test;
    }

    public void setTest(Boolean test) {
        this.test = test;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public void setPeriodStart(LocalDate periodStart) {
        this.periodStart = periodStart;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }

    public void setPeriodEnd(LocalDate periodEnd) {
        this.periodEnd = periodEnd;
    }

    public RunStatus getStatus() {
        return status == null ? null : RunStatus.fromId(status);
    }

    public void setStatus(RunStatus status) {
        this.status = status == null ? null : status.getId();
    }

    public TriggerType getTriggerType() {
        return triggerType == null ? null : TriggerType.fromId(triggerType);
    }

    public void setTriggerType(TriggerType triggerType) {
        this.triggerType = triggerType == null ? null : triggerType.getId();
    }

    public String getStartedBy() {
        return startedBy;
    }

    public void setStartedBy(String startedBy) {
        this.startedBy = startedBy;
    }

    public OffsetDateTime getQueuedAt() {
        return queuedAt;
    }

    public void setQueuedAt(OffsetDateTime queuedAt) {
        this.queuedAt = queuedAt;
    }

    public OffsetDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(OffsetDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public OffsetDateTime getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(OffsetDateTime finishedAt) {
        this.finishedAt = finishedAt;
    }

    public Long getRowsTotal() {
        return rowsTotal;
    }

    public void setRowsTotal(Long rowsTotal) {
        this.rowsTotal = rowsTotal;
    }

    public Long getRowsNew() {
        return rowsNew;
    }

    public void setRowsNew(Long rowsNew) {
        this.rowsNew = rowsNew;
    }

    public Long getRowsUpdated() {
        return rowsUpdated;
    }

    public void setRowsUpdated(Long rowsUpdated) {
        this.rowsUpdated = rowsUpdated;
    }

    public Long getRowsClosed() {
        return rowsClosed;
    }

    public void setRowsClosed(Long rowsClosed) {
        this.rowsClosed = rowsClosed;
    }

    public Long getRowsError() {
        return rowsError;
    }

    public void setRowsError(Long rowsError) {
        this.rowsError = rowsError;
    }

    public String getExecutedSql() {
        return executedSql;
    }

    public void setExecutedSql(String executedSql) {
        this.executedSql = executedSql;
    }

    public String getErrorText() {
        return errorText;
    }

    public void setErrorText(String errorText) {
        this.errorText = errorText;
    }

    @Override
    public String sysCodePrefix() {
        return "ALR";
    }

    public Metric getMetric() {
        return metric;
    }

    public void setMetric(Metric metric) {
        this.metric = metric;
    }

    public AllocModel getModel() {
        return model;
    }

    public void setModel(AllocModel model) {
        this.model = model;
    }
}
