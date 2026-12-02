package uz.kapitalbank.allocation.entity;

import io.jmix.core.DeletePolicy;
import io.jmix.core.entity.annotation.JmixGeneratedValue;
import io.jmix.core.entity.annotation.OnDeleteInverse;
import io.jmix.core.metamodel.annotation.InstanceName;
import io.jmix.core.metamodel.annotation.JmixEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

@JmixEntity
@Table(schema = "alloc", name = "ALLOC_STEP", uniqueConstraints = @UniqueConstraint(name = "UK_ALLOC_STEP_NO", columnNames = {"MODEL_ID", "STEP_NO"}), indexes = {
        @Index(name = "IDX_ALLOC_STEP_MODEL_ID", columnList = "MODEL_ID"),
        @Index(name = "IDX_ALLOC_STEP_FROM_GROUP_ID", columnList = "FROM_GROUP_ID"),
        @Index(name = "IDX_ALLOC_STEP_TO_GROUP_ID", columnList = "TO_GROUP_ID"),
        @Index(name = "IDX_ALLOC_STEP_AMOUNT_METRIC_ID", columnList = "AMOUNT_METRIC_ID")
})
@Entity
public class AllocStep {
    @JmixGeneratedValue
    @Column(name = "ID", nullable = false)
    @Id
    private UUID id;

    @Version
    @Column(name = "VERSION", nullable = false)
    private Integer version;

    @OnDeleteInverse(DeletePolicy.CASCADE)
    @JoinColumn(name = "MODEL_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private AllocModel model;

    @Column(name = "STEP_NO", nullable = false)
    private Integer stepNo = 0;

    @InstanceName
    @Column(name = "STEP_NAME", nullable = false, length = 128)
    private String stepName;

    @Column(name = "LINK_SOURCE", nullable = false, length = 16)
    private String linkSource = "OBJECT_LINK";

    @JoinColumn(name = "FROM_GROUP_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private ObjectGroup fromGroup;

    @JoinColumn(name = "TO_GROUP_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private ObjectGroup toGroup;

    @Column(name = "AMOUNT_SOURCE", nullable = false, length = 16)
    private String amountSource = "METRIC";

    @JoinColumn(name = "AMOUNT_METRIC_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    private Metric amountMetric;

    @Column(name = "DESCRIPTION", length = 512)
    private String description;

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

    public AllocModel getModel() {
        return model;
    }

    public void setModel(AllocModel model) {
        this.model = model;
    }

    public Integer getStepNo() {
        return stepNo;
    }

    public void setStepNo(Integer stepNo) {
        this.stepNo = stepNo;
    }

    public String getStepName() {
        return stepName;
    }

    public void setStepName(String stepName) {
        this.stepName = stepName;
    }

    public ObjectGroup getFromGroup() {
        return fromGroup;
    }

    public void setFromGroup(ObjectGroup fromGroup) {
        this.fromGroup = fromGroup;
    }

    public ObjectGroup getToGroup() {
        return toGroup;
    }

    public void setToGroup(ObjectGroup toGroup) {
        this.toGroup = toGroup;
    }

    public Metric getAmountMetric() {
        return amountMetric;
    }

    public void setAmountMetric(Metric amountMetric) {
        this.amountMetric = amountMetric;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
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

    public LinkSource getLinkSource() {
        return linkSource == null ? null : LinkSource.fromId(linkSource);
    }

    public void setLinkSource(LinkSource linkSource) {
        this.linkSource = linkSource == null ? null : linkSource.getId();
    }

    public AmountSource getAmountSource() {
        return amountSource == null ? null : AmountSource.fromId(amountSource);
    }

    public void setAmountSource(AmountSource amountSource) {
        this.amountSource = amountSource == null ? null : amountSource.getId();
    }
}
