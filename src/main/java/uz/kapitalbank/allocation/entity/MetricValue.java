package uz.kapitalbank.allocation.entity;

import io.jmix.core.entity.annotation.JmixGeneratedValue;
import io.jmix.core.metamodel.annotation.JmixEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@JmixEntity
@Table(schema = "alloc", name = "METRIC_VALUE", indexes = {
        @Index(name = "IDX_METRIC_VALUE_METRIC_ID", columnList = "METRIC_ID"),
        @Index(name = "IDX_METRIC_VALUE_OBJECT_ID", columnList = "OBJECT_ID"),
        @Index(name = "IDX_METRIC_VALUE_LINKED_OBJECT_ID", columnList = "LINKED_OBJECT_ID"),
        @Index(name = "IDX_METRIC_VALUE_RUN_ID", columnList = "RUN_ID"),
        @Index(name = "IDX_METRIC_VALUE_PERIOD", columnList = "METRIC_ID, PERIOD_START")
})
@Entity
public class MetricValue {
    @JmixGeneratedValue
    @Column(name = "ID", nullable = false)
    @Id
    private UUID id;

    @Version
    @Column(name = "VERSION", nullable = false)
    private Integer version;

    @JoinColumn(name = "METRIC_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Metric metric;

    @Column(name = "PERIOD_START", nullable = false)
    private LocalDate periodStart;

    @Column(name = "PERIOD_END", nullable = false)
    private LocalDate periodEnd;

    @JoinColumn(name = "OBJECT_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private AllocObject allocObject;

    @JoinColumn(name = "LINKED_OBJECT_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private AllocObject linkedObject;

    @Column(name = "SUBJECT_CODE", length = 50)
    private String subjectCode;

    @Column(name = "VAL", precision = 28, scale = 6)
    private BigDecimal val;

    @JoinColumn(name = "RUN_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private CalcRun run;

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

    public Metric getMetric() {
        return metric;
    }

    public void setMetric(Metric metric) {
        this.metric = metric;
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

    public AllocObject getAllocObject() {
        return allocObject;
    }

    public void setAllocObject(AllocObject allocObject) {
        this.allocObject = allocObject;
    }

    public AllocObject getLinkedObject() {
        return linkedObject;
    }

    public void setLinkedObject(AllocObject linkedObject) {
        this.linkedObject = linkedObject;
    }

    public String getSubjectCode() {
        return subjectCode;
    }

    public void setSubjectCode(String subjectCode) {
        this.subjectCode = subjectCode;
    }

    public BigDecimal getVal() {
        return val;
    }

    public void setVal(BigDecimal val) {
        this.val = val;
    }

    public CalcRun getRun() {
        return run;
    }

    public void setRun(CalcRun run) {
        this.run = run;
    }
}
