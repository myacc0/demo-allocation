package uz.kapitalbank.allocation.entity;

import io.jmix.core.entity.annotation.JmixGeneratedValue;
import io.jmix.core.metamodel.annotation.InstanceName;
import io.jmix.core.metamodel.annotation.JmixEntity;
import jakarta.annotation.PostConstruct;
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
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

@JmixEntity
@Table(schema = "alloc", name = "METRIC", indexes = {
        @Index(name = "IDX_METRIC_METRIC_GROUP_ID", columnList = "METRIC_GROUP_ID"),
        @Index(name = "IDX_METRIC_VALUE_TYPE_ID", columnList = "VALUE_TYPE_ID"),
        @Index(name = "IDX_METRIC_CALC_PERIOD_ID", columnList = "CALC_PERIOD_ID"),
        @Index(name = "IDX_METRIC_OBJECT_GROUP_ID", columnList = "OBJECT_GROUP_ID"),
        @Index(name = "IDX_METRIC_LINKED_GROUP_ID", columnList = "LINKED_GROUP_ID"),
        @Index(name = "IDX_METRIC_SYS_CODE", columnList = "SYS_CODE", unique = true),
        @Index(name = "IDX_METRIC_CODE", columnList = "METRIC_CODE", unique = true)
})
@Entity
public class Metric implements HasSysCode {
    @JmixGeneratedValue
    @Column(name = "ID", nullable = false)
    @Id
    private UUID id;

    @Version
    @Column(name = "VERSION", nullable = false)
    private Integer version;

    @Column(name = "SYS_CODE", nullable = false, length = 20)
    private String sysCode;

    @Column(name = "METRIC_CODE", nullable = false, length = 64)
    private String metricCode;

    @InstanceName
    @Column(name = "METRIC_NAME", nullable = false, length = 256)
    private String metricName;

    @JoinColumn(name = "METRIC_GROUP_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private MetricGroup metricGroup;

    @JoinColumn(name = "VALUE_TYPE_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private MetricValueType valueType;

    @JoinColumn(name = "CALC_PERIOD_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private CalcPeriod calcPeriod;

    @Column(name = "GRAIN", nullable = false, length = 12)
    private String grain = "OBJECT";

    @JoinColumn(name = "OBJECT_GROUP_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private ObjectGroup objectGroup;

    @JoinColumn(name = "LINKED_GROUP_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private ObjectGroup linkedGroup;

    @Column(name = "CALC_KIND", nullable = false, length = 12)
    private String calcKind = "SCRIPT";

    @Lob
    @Column(name = "VALUE_SQL")
    private String valueSql;

    @Column(name = "FORMULA", length = 1024)
    private String formula;

    @Column(name = "IS_ACTIVE", nullable = false)
    private Boolean active = true;

    @Column(name = "SCHEDULE_CRON", length = 64)
    private String scheduleCron;

    @Column(name = "DESCRIPTION", length = 512)
    private String description;

    @Column(name = "START_DATE", nullable = false)
    private LocalDate startDate;

    @Column(name = "END_DATE")
    private LocalDate endDate;

    @CreatedBy
    @Column(name = "CREATED_BY", length = 100)
    private String createdBy;

    @CreatedDate
    @Column(name = "CREATED_DATE")
    private OffsetDateTime createdDate;

    @LastModifiedBy
    @Column(name = "LAST_MODIFIED_BY", length = 100)
    private String lastModifiedBy;

    @LastModifiedDate
    @Column(name = "LAST_MODIFIED_DATE")
    private OffsetDateTime lastModifiedDate;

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

    public String getMetricCode() {
        return metricCode;
    }

    public void setMetricCode(String metricCode) {
        this.metricCode = metricCode;
    }

    public String getMetricName() {
        return metricName;
    }

    public void setMetricName(String metricName) {
        this.metricName = metricName;
    }

    public MetricGroup getMetricGroup() {
        return metricGroup;
    }

    public void setMetricGroup(MetricGroup metricGroup) {
        this.metricGroup = metricGroup;
    }

    public MetricValueType getValueType() {
        return valueType;
    }

    public void setValueType(MetricValueType valueType) {
        this.valueType = valueType;
    }

    public CalcPeriod getCalcPeriod() {
        return calcPeriod;
    }

    public void setCalcPeriod(CalcPeriod calcPeriod) {
        this.calcPeriod = calcPeriod;
    }

    public ObjectGroup getObjectGroup() {
        return objectGroup;
    }

    public void setObjectGroup(ObjectGroup objectGroup) {
        this.objectGroup = objectGroup;
    }

    public ObjectGroup getLinkedGroup() {
        return linkedGroup;
    }

    public void setLinkedGroup(ObjectGroup linkedGroup) {
        this.linkedGroup = linkedGroup;
    }

    public String getValueSql() {
        return valueSql;
    }

    public void setValueSql(String valueSql) {
        this.valueSql = valueSql;
    }

    public String getFormula() {
        return formula;
    }

    public void setFormula(String formula) {
        this.formula = formula;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public OffsetDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(OffsetDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public String getLastModifiedBy() {
        return lastModifiedBy;
    }

    public void setLastModifiedBy(String lastModifiedBy) {
        this.lastModifiedBy = lastModifiedBy;
    }

    public OffsetDateTime getLastModifiedDate() {
        return lastModifiedDate;
    }

    public void setLastModifiedDate(OffsetDateTime lastModifiedDate) {
        this.lastModifiedDate = lastModifiedDate;
    }

    public MetricGrain getGrain() {
        return grain == null ? null : MetricGrain.fromId(grain);
    }

    public void setGrain(MetricGrain grain) {
        this.grain = grain == null ? null : grain.getId();
    }

    public CalcKind getCalcKind() {
        return calcKind == null ? null : CalcKind.fromId(calcKind);
    }

    public void setCalcKind(CalcKind calcKind) {
        this.calcKind = calcKind == null ? null : calcKind.getId();
    }

    @Override
    public String sysCodePrefix() {
        return "MTR";
    }

    @PostConstruct
    public void initStartDate() {
        if (startDate == null) {
            startDate = LocalDate.now();
        }
    }

    public String getScheduleCron() {
        return scheduleCron;
    }

    public void setScheduleCron(String scheduleCron) {
        this.scheduleCron = scheduleCron;
    }
}
