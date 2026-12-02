package uz.kapitalbank.allocation.entity;

import io.jmix.core.entity.annotation.JmixGeneratedValue;
import io.jmix.core.metamodel.annotation.InstanceName;
import io.jmix.core.metamodel.annotation.JmixEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.UUID;

@JmixEntity
@Table(schema = "alloc", name = "CALC_PERIOD", indexes = {
        @Index(name = "IDX_CALC_PERIOD_CODE", columnList = "CODE", unique = true)
})
@Entity
public class CalcPeriod {
    @JmixGeneratedValue
    @Column(name = "ID", nullable = false)
    @Id
    private UUID id;

    @Version
    @Column(name = "VERSION", nullable = false)
    private Integer version;

    @Column(name = "CODE", nullable = false, length = 10)
    private String code;

    @InstanceName
    @Column(name = "NAME", nullable = false, length = 64)
    private String name;

    @Column(name = "TRUNC_UNIT", nullable = false, length = 10)
    private String truncUnit;

    @Column(name = "SORT_ORDER", nullable = false)
    private Integer sortOrder = 0;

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

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTruncUnit() {
        return truncUnit;
    }

    public void setTruncUnit(String truncUnit) {
        this.truncUnit = truncUnit;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
