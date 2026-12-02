package uz.kapitalbank.allocation.integration;

/**
 * Query rejected or failed in the external data source.
 */
public class SqlQueryException extends RuntimeException {

    public SqlQueryException(String message) {
        super(message);
    }

    public SqlQueryException(String message, Throwable cause) {
        super(message, cause);
    }
}
