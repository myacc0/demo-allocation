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
@Table(schema = "alloc", name = "ALLOC_RESULT", indexes = {
        @Index(name = "IDX_ALLOC_RESULT_TO_OBJECT", columnList = "TO_OBJECT_ID, PERIOD_START"),
        @Index(name = "IDX_ALLOC_RESULT_OBJECT_LINK_ID", columnList = "OBJECT_LINK_ID"),
        @Index(name = "IDX_ALLOC_RESULT_SUBJECT_LINK_ID", columnList = "SUBJECT_LINK_ID"),
        @Index(name = "IDX_ALLOC_RESULT_RUN_ID", columnList = "RUN_ID"),
        @Index(name = "IDX_ALLOC_RESULT_PERIOD", columnList = "MODEL_ID, PERIOD_START")
})
@Entity
public class AllocResult {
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

    @JoinColumn(name = "TO_OBJECT_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private AllocObject toObject;

    @JoinColumn(name = "OBJECT_LINK_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private ObjectLink objectLink;

    @JoinColumn(name = "SUBJECT_LINK_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private SubjectLink subjectLink;

    @Column(name = "WEIGHT", nullable = false, precision = 18, scale = 10)
    private BigDecimal weight;

    @Column(name = "AMOUNT", nullable = false, precision = 28, scale = 2)
    private BigDecimal amount;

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

    public AllocObject getToObject() {
        return toObject;
    }

    public void setToObject(AllocObject toObject) {
        this.toObject = toObject;
    }

    public ObjectLink getObjectLink() {
        return objectLink;
    }

    public void setObjectLink(ObjectLink objectLink) {
        this.objectLink = objectLink;
    }

    public SubjectLink getSubjectLink() {
        return subjectLink;
    }

    public void setSubjectLink(SubjectLink subjectLink) {
        this.subjectLink = subjectLink;
    }

    public BigDecimal getWeight() {
        return weight;
    }

    public void setWeight(BigDecimal weight) {
        this.weight = weight;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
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
}
