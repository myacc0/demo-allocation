package uz.kapitalbank.allocation.entity;

import io.jmix.core.entity.annotation.JmixGeneratedValue;
import io.jmix.core.metamodel.annotation.Composition;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

@JmixEntity
@Table(schema = "alloc", name = "ALLOC_MODEL", indexes = {
        @Index(name = "IDX_ALLOC_MODEL_CALC_PERIOD_ID", columnList = "CALC_PERIOD_ID"),
        @Index(name = "IDX_ALLOC_MODEL_SYS_CODE", columnList = "SYS_CODE", unique = true),
        @Index(name = "IDX_ALLOC_MODEL_CODE", columnList = "MODEL_CODE", unique = true)
})
@Entity
public class AllocModel implements HasSysCode {
    @JmixGeneratedValue
    @Column(name = "ID", nullable = false)
    @Id
    private UUID id;

    @Version
    @Column(name = "VERSION", nullable = false)
    private Integer version;

    @Column(name = "SYS_CODE", nullable = false, length = 20)
    private String sysCode;

    @Column(name = "MODEL_CODE", nullable = false, length = 50)
    private String modelCode;

    @InstanceName
    @Column(name = "MODEL_NAME", nullable = false, length = 256)
    private String modelName;

    @JoinColumn(name = "CALC_PERIOD_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private CalcPeriod calcPeriod;

    @Column(name = "STATUS", nullable = false, length = 16)
    private String status = "DRAFT";

    @Column(name = "SCHEDULE_CRON", length = 64)
    private String scheduleCron;

    @Column(name = "DESCRIPTION", length = 512)
    private String description;

    @Column(name = "START_DATE", nullable = false)
    private LocalDate startDate;

    @Column(name = "END_DATE")
    private LocalDate endDate;

    @Composition
    @OrderBy("stepNo")
    @OneToMany(mappedBy = "model")
    private List<AllocStep> steps;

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

    public String getModelCode() {
        return modelCode;
    }

    public void setModelCode(String modelCode) {
        this.modelCode = modelCode;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public CalcPeriod getCalcPeriod() {
        return calcPeriod;
    }

    public void setCalcPeriod(CalcPeriod calcPeriod) {
        this.calcPeriod = calcPeriod;
    }

    public String getScheduleCron() {
        return scheduleCron;
    }

    public void setScheduleCron(String scheduleCron) {
        this.scheduleCron = scheduleCron;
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

    public ModelStatus getStatus() {
        return status == null ? null : ModelStatus.fromId(status);
    }

    public void setStatus(ModelStatus status) {
        this.status = status == null ? null : status.getId();
    }

    @Override
    public String sysCodePrefix() {
        return "ALM";
    }

    @PostConstruct
    public void initStartDate() {
        if (startDate == null) {
            startDate = LocalDate.now();
        }
    }

    public List<AllocStep> getSteps() {
        return steps;
    }

    public void setSteps(List<AllocStep> steps) {
        this.steps = steps;
    }
}
