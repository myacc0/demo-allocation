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
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.util.UUID;

@JmixEntity
@Table(schema = "alloc", name = "CALC_RUN_STEP", indexes = {
        @Index(name = "IDX_CALC_RUN_STEP_RUN_ID", columnList = "RUN_ID")
})
@Entity
public class CalcRunStep {
    @JmixGeneratedValue
    @Column(name = "ID", nullable = false)
    @Id
    private UUID id;

    @Version
    @Column(name = "VERSION", nullable = false)
    private Integer version;

    @JoinColumn(name = "RUN_ID", nullable = false)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private CalcRun run;

    @Column(name = "STEP_NO", nullable = false)
    private Integer stepNo = 0;

    @InstanceName
    @Column(name = "STEP_NAME", nullable = false, length = 128)
    private String stepName;

    @Column(name = "STATUS", nullable = false, length = 16)
    private String status;

    @Column(name = "DONORS_CNT")
    private Long donorsCnt;

    @Column(name = "RECEIVERS_CNT")
    private Long receiversCnt;

    @Column(name = "AMOUNT_SOURCE", precision = 28, scale = 2)
    private BigDecimal amountSource;

    @Column(name = "AMOUNT_ALLOCATED", precision = 28, scale = 2)
    private BigDecimal amountAllocated;

    @Column(name = "AMOUNT_UNALLOCATED", precision = 28, scale = 2)
    private BigDecimal amountUnallocated;

    @Column(name = "DURATION_MS")
    private Long durationMs;

    @Column(name = "MESSAGE", length = 2048)
    private String message;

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

    public CalcRun getRun() {
        return run;
    }

    public void setRun(CalcRun run) {
        this.run = run;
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

    public Long getDonorsCnt() {
        return donorsCnt;
    }

    public void setDonorsCnt(Long donorsCnt) {
        this.donorsCnt = donorsCnt;
    }

    public Long getReceiversCnt() {
        return receiversCnt;
    }

    public void setReceiversCnt(Long receiversCnt) {
        this.receiversCnt = receiversCnt;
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

    public BigDecimal getAmountUnallocated() {
        return amountUnallocated;
    }

    public void setAmountUnallocated(BigDecimal amountUnallocated) {
        this.amountUnallocated = amountUnallocated;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public StepStatus getStatus() {
        return status == null ? null : StepStatus.fromId(status);
    }

    public void setStatus(StepStatus status) {
        this.status = status == null ? null : status.getId();
    }
}
