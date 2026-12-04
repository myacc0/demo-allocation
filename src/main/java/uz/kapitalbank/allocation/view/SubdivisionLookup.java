package uz.kapitalbank.allocation.view;

import io.jmix.core.Messages;
import io.jmix.flowui.DialogWindows;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.view.View;
import org.springframework.stereotype.Component;
import uz.kapitalbank.allocation.entity.orgstructure.OrgStructureSubdivision;
import uz.kapitalbank.allocation.view.catalog.OrgStructureSubdivisionListView;

import java.util.Collection;
import java.util.function.Consumer;

/**
 * Picks a subdivision in the tree of {@link OrgStructureSubdivisionListView}, opened in a dialog, for a field that
 * stores the code of the subdivision (its id) rather than a reference to it.
 */
@Component
public class SubdivisionLookup {

    private final DialogWindows dialogWindows;
    private final Notifications notifications;
    private final Messages messages;

    public SubdivisionLookup(DialogWindows dialogWindows, Notifications notifications, Messages messages) {
        this.dialogWindows = dialogWindows;
        this.notifications = notifications;
        this.messages = messages;
    }

    /**
     * @param allowedCodes codes of the subdivisions that may be picked: the tree shows closed and inactive ones too,
     *                     so that the open ones keep their place in the hierarchy
     * @param codeHandler  receives the code of the picked subdivision
     */
    public void open(View<?> origin, Collection<String> allowedCodes, Consumer<String> codeHandler) {
        dialogWindows.lookup(origin, OrgStructureSubdivision.class)
                .withViewClass(OrgStructureSubdivisionListView.class)
                .withSelectValidator(context -> {
                    boolean allowed = context.getSelectedItems().stream()
                            .allMatch(subdivision -> allowedCodes.contains(subdivision.getId()));
                    if (!allowed) {
                        notifications.create(messages.getMessage(SubdivisionLookup.class, "subdivisionNotInEffect"))
                                .withType(Notifications.Type.WARNING)
                                .show();
                    }
                    return allowed;
                })
                .withSelectHandler(selected -> selected.stream()
                        .findFirst()
                        .ifPresent(subdivision -> codeHandler.accept(subdivision.getId())))
                .open();
    }
}
