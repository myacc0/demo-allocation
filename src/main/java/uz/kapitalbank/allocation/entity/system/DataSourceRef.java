package uz.kapitalbank.allocation.entity.system;

import io.jmix.core.entity.annotation.JmixGeneratedValue;
import io.jmix.core.metamodel.annotation.InstanceName;
import io.jmix.core.metamodel.annotation.JmixEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * The name users see for a data store of the application: a connection of {@code application.properties},
 * {@code main} or one of {@code jmix.core.additional-stores}. The rules of the data quality module, the bands of
 * the reports and the query parameters of the reports keep the technical name of the store; the selects of the
 * store and the columns that show it take the name from here, see
 * {@link uz.kapitalbank.allocation.service.datasource.DataSourceRefService}. A store without a record is shown by its
 * technical name.
 *
 * <p>The record only describes a connection: the connection itself is configured in the properties. A record is
 * removed for good, so its code is free again at once.
 */
@JmixEntity
@Table(name = "ALLOC_DATA_SOURCE_REF", uniqueConstraints = {
        @UniqueConstraint(name = DataSourceRef.CODE_UNIQUE_CONSTRAINT, columnNames = "CODE")
})
@Entity
public class DataSourceRef {

    public static final String ENTITY_NAME = "DataSourceRef";
    public static final String CODE_UNIQUE_CONSTRAINT = "IDX_ALLOC_DATA_SOURCE_REF_UNQ_CODE";

    @JmixGeneratedValue
    @Column(name = "ID", nullable = false)
    @Id
    private UUID id;

    /** The technical name of the store: {@code main} or a name of {@code jmix.core.additional-stores}. */
    @Column(name = "CODE", nullable = false, length = 100)
    @NotNull
    private String code;

    @InstanceName
    @Column(name = "NAME", nullable = false)
    @NotNull
    private String name;

    /** The place of the store in the selects, ascending; stores without one follow, in the order of the properties. */
    @Column(name = "SORT_ORDER")
    private Integer sortOrder;

    @Version
    @Column(name = "VERSION", nullable = false)
    private Integer version;

    @CreatedBy
    @Column(name = "CREATED_BY")
    private String createdBy;

    @CreatedDate
    @Column(name = "CREATED_DATE")
    private OffsetDateTime createdDate;

    @LastModifiedBy
    @Column(name = "LAST_MODIFIED_BY")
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

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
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
}
