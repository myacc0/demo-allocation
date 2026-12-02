package uz.kapitalbank.allocation.exception;

import io.jmix.core.Messages;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.exception.AbstractUiExceptionHandler;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Explains a failed delete of a record that other records refer to.
 */
@Component
public class ReferencedRecordExceptionHandler extends AbstractUiExceptionHandler implements Ordered {

    private final Notifications notifications;
    private final Messages messages;

    public ReferencedRecordExceptionHandler(Notifications notifications, Messages messages) {
        super("org.eclipse.persistence.exceptions.DatabaseException",
                "java.sql.SQLIntegrityConstraintViolationException",
                "org.postgresql.util.PSQLException");
        this.notifications = notifications;
        this.messages = messages;
    }

    @Override
    protected boolean canHandle(String className, String message, Throwable throwable) {
        return message != null && message.toLowerCase(Locale.ROOT).contains("foreign key");
    }

    @Override
    protected void doHandle(String className, String message, Throwable throwable) {
        notifications.create(messages.getMessage("uz.kapitalbank.allocation", "referencedRecord.title"),
                        messages.getMessage("uz.kapitalbank.allocation", "referencedRecord.text"))
                .withType(Notifications.Type.WARNING)
                .show();
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
