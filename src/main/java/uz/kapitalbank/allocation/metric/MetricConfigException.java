package uz.kapitalbank.allocation.metric;

/**
 * Metric settings do not allow a calculation; the message is localized and shown to the user.
 */
public class MetricConfigException extends RuntimeException {

    public MetricConfigException(String message) {
        super(message);
    }
}
