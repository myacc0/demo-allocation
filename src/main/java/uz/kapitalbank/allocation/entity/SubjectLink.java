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
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

@JmixEntity
@Table(schema = "alloc", name = "SUBJECT_LINK", indexes = {
        @Index(name = "IDX_SUBJECT_LINK_WEIGHT_METRIC_ID", columnList = "WEIGHT_METRIC_ID"),
        @Index(name = "IDX_SUBJECT_LINK_ROLE_ID", columnList = "ROLE_ID"),
        @Index(name = "IDX_SUBJECT_LINK_SUBJECT_CODE", columnList = "SUBJECT_CODE"),
        @Index(name = "IDX_SUBJECT_LINK_TO_OBJECT_ID", columnList = "TO_OBJECT_ID"),
        @Index(name = "IDX_SUBJECT_LINK_TO_GROUP_ID", columnList = "TO_GROUP_ID"),
        @Index(name = "IDX_SUBJECT_LINK_SYS_CODE", columnList = "SYS_CODE", unique = true)
})
@Entity
public class SubjectLink implements HasSysCode {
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

    @Column(name = "SUBJECT_TYPE", nullable = false, length = 12)
    private String subjectType = "DEPARTMENT";

    @Column(name = "SUBJECT_CODE", nullable = false, length = 50)
    private String subjectCode;

    @Column(name = "SUBJECT_NAME", length = 256)
    private String subjectName;

    @JoinColumn(name = "ROLE_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private SubjectRole role;

    @JoinColumn(name = "TO_OBJECT_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private AllocObject toObject;

    @JoinColumn(name = "TO_GROUP_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private ObjectGroup toGroup;

    @Column(name = "WEIGHT_MODE", nullable = false, length = 12)
    private String weightMode = "EQUAL";

    @Column(name = "WEIGHT_PCT", precision = 9, scale = 4)
    private BigDecimal weightPct;

    @JoinColumn(name = "WEIGHT_METRIC_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private Metric weightMetric;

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

    public String getSysCode() {
        return sysCode;
    }

    public void setSysCode(String sysCode) {
        this.sysCode = sysCode;
    }

    public String getSubjectCode() {
        return subjectCode;
    }

    public void setSubjectCode(String subjectCode) {
        this.subjectCode = subjectCode;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = subjectName;
    }

    public SubjectRole getRole() {
        return role;
    }

    public void setRole(SubjectRole role) {
        this.role = role;
    }

    public AllocObject getToObject() {
        return toObject;
    }

    public void setToObject(AllocObject toObject) {
        this.toObject = toObject;
    }

    public ObjectGroup getToGroup() {
        return toGroup;
    }

    public void setToGroup(ObjectGroup toGroup) {
        this.toGroup = toGroup;
    }

    public BigDecimal getWeightPct() {
        return weightPct;
    }

    public void setWeightPct(BigDecimal weightPct) {
        this.weightPct = weightPct;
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

    public SubjectType getSubjectType() {
        return subjectType == null ? null : SubjectType.fromId(subjectType);
    }

    public void setSubjectType(SubjectType subjectType) {
        this.subjectType = subjectType == null ? null : subjectType.getId();
    }

    public WeightMode getWeightMode() {
        return weightMode == null ? null : WeightMode.fromId(weightMode);
    }

    public void setWeightMode(WeightMode weightMode) {
        this.weightMode = weightMode == null ? null : weightMode.getId();
    }

    @Override
    public String sysCodePrefix() {
        return "SLK";
    }

    @PostConstruct
    public void initStartDate() {
        if (startDate == null) {
            startDate = LocalDate.now();
        }
    }

    public Metric getWeightMetric() {
        return weightMetric;
    }

    public void setWeightMetric(Metric weightMetric) {
        this.weightMetric = weightMetric;
    }
}
