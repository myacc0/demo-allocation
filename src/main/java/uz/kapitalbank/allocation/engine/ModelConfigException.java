package uz.kapitalbank.allocation.engine;

/**
 * Model settings do not allow a calculation; the message is localized and shown to the user.
 */
public class ModelConfigException extends RuntimeException {

    public ModelConfigException(String message) {
        super(message);
    }
}
