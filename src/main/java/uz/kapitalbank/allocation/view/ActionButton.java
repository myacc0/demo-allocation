package uz.kapitalbank.allocation.view;

import io.jmix.flowui.kit.action.Action;
import io.jmix.flowui.kit.component.button.JmixButton;
import org.jspecify.annotations.Nullable;
import org.springframework.util.StringUtils;

import java.util.Set;

/**
 * Button that shows well-known list actions as an icon, with the action text as a tooltip.
 */
public class ActionButton extends JmixButton {

    public static final String ICON_ONLY_CLASS_NAME = "alloc-icon-button";

    private static final Set<String> ICON_ONLY_ACTION_IDS = Set.of("createAction", "editAction", "removeAction",
            "readAction", "refreshAction", "excelExportAction", "runAction", "moveUpAction", "moveDownAction");

    @Override
    public void setAction(@Nullable Action action, boolean overrideComponentProperties) {
        super.setAction(action, overrideComponentProperties);
        boolean iconOnly = action != null && ICON_ONLY_ACTION_IDS.contains(action.getId()) && getIcon() != null
                && StringUtils.hasText(getText());
        setClassName(ICON_ONLY_CLASS_NAME, iconOnly);
        if (iconOnly) {
            setTooltipText(getText());
            setAriaLabel(getText());
        }
    }
}
