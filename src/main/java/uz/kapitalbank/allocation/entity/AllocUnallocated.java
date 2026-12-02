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
@Table(schema = "alloc", name = "ALLOC_UNALLOCATED", indexes = {
        @Index(name = "IDX_ALLOC_UNALLOCATED_MODEL_ID", columnList = "MODEL_ID"),
        @Index(name = "IDX_ALLOC_UNALLOCATED_FROM_OBJECT_ID", columnList = "FROM_OBJECT_ID"),
        @Index(name = "IDX_ALLOC_UNALLOCATED_RUN_ID", columnList = "RUN_ID"),
        @Index(name = "IDX_ALLOC_UNALLOCATED_PERIOD", columnList = "MODEL_ID, PERIOD_START")
})
@Entity
public class AllocUnallocated {
    @JmixGeneratedValue
    @Column(name = "ID", nullable = false)
    @Id
    private UUID id;

    @Version
    @Column(name = "VERSION", nullable = false)
    private Integer version;

    @JoinColumn(name = "MODEL_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private AllocModel model;

    @Column(name = "PERIOD_START", nullable = false)
    private LocalDate periodStart;

    @Column(name = "PERIOD_END", nullable = false)
    private LocalDate periodEnd;

    @Column(name = "STEP_NO", nullable = false)
    private Integer stepNo = 0;

    @Column(name = "FROM_TYPE", nullable = false, length = 16)
    private String fromType;

    @JoinColumn(name = "FROM_OBJECT_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private AllocObject fromObject;

    @Column(name = "FROM_SUBJECT_CODE", length = 50)
    private String fromSubjectCode;

    @Column(name = "AMOUNT_SOURCE", nullable = false, precision = 28, scale = 2)
    private BigDecimal amountSource;

    @Column(name = "AMOUNT_ALLOCATED", nullable = false, precision = 28, scale = 2)
    private BigDecimal amountAllocated;

    @Column(name = "AMOUNT_REST", nullable = false, precision = 28, scale = 2)
    private BigDecimal amountRest;

    @Column(name = "REASON", nullable = false, length = 16)
    private String reason;

    @JoinColumn(name = "RUN_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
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

    public AllocModel getModel() {
        return model;
    }

    public void setModel(AllocModel model) {
        this.model = model;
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

    public Integer getStepNo() {
        return stepNo;
    }

    public void setStepNo(Integer stepNo) {
        this.stepNo = stepNo;
    }

    public AllocObject getFromObject() {
        return fromObject;
    }

    public void setFromObject(AllocObject fromObject) {
        this.fromObject = fromObject;
    }

    public String getFromSubjectCode() {
        return fromSubjectCode;
    }

    public void setFromSubjectCode(String fromSubjectCode) {
        this.fromSubjectCode = fromSubjectCode;
    }

    public BigDecimal getAmountSource() {
        return amountSource;
    }

    public void setAmountSource(BigDecimal amountSource) {
        this.amountSource = amountSource;
    }

    public BigDecimal getAmountAllocated() {
        return amountAllocated;
    }

    public void setAmountAllocated(BigDecimal amountAllocated) {
        this.amountAllocated = amountAllocated;
    }

    public BigDecimal getAmountRest() {
        return amountRest;
    }

    public void setAmountRest(BigDecimal amountRest) {
        this.amountRest = amountRest;
    }

    public CalcRun getRun() {
        return run;
    }

    public void setRun(CalcRun run) {
        this.run = run;
    }

    public DonorType getFromType() {
        return fromType == null ? null : DonorType.fromId(fromType);
    }

    public void setFromType(DonorType fromType) {
        this.fromType = fromType == null ? null : fromType.getId();
    }

    public UnallocatedReason getReason() {
        return reason == null ? null : UnallocatedReason.fromId(reason);
    }

    public void setReason(UnallocatedReason reason) {
        this.reason = reason == null ? null : reason.getId();
    }
}
