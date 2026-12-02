package uz.kapitalbank.allocation.view;

import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.data.renderer.Renderer;
import io.jmix.core.Messages;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

/**
 * Renders statuses and modes of grid rows as colored badges.
 */
public final class StatusBadges {

    private StatusBadges() {
    }

    /**
     * @param status value of the row to show; an empty cell for {@code null}
     */
    public static <T> Renderer<T> renderer(Messages messages, Function<T, @Nullable Enum<?>> status) {
        return new ComponentRenderer<>(item -> {
            Enum<?> value = status.apply(item);
            return value == null ? new Span() : badge(messages.getMessage(value), value.name());
        });
    }

    private static Span badge(String text, String statusName) {
        Span badge = new Span(text);
        badge.getElement().getThemeList().add("badge");
        switch (statusName) {
            case "SUCCESS", "ACTIVE" -> badge.addClassName("alloc-badge-ok");
            case "FAILED", "CONTROL_FAILED" -> badge.addClassName("alloc-badge-error");
            case "RUNNING", "AUTO" -> badge.addClassName("alloc-badge-progress");
            default -> badge.getElement().getThemeList().add("contrast");
        }
        return badge;
    }
}
