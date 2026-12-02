package uz.kapitalbank.allocation.entity;

/**
 * Entity with a human-readable system code issued by a per-prefix counter, e.g. {@code OBJ-000001}.
 */
public interface HasSysCode {

    String getSysCode();

    void setSysCode(String sysCode);

    String sysCodePrefix();
}
