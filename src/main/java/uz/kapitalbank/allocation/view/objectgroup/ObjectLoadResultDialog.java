package uz.kapitalbank.allocation.view.objectgroup;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import io.jmix.flowui.Dialogs;
import io.jmix.flowui.view.MessageBundle;
import uz.kapitalbank.allocation.service.ObjectLoadResult;

import java.util.stream.Collectors;

final class ObjectLoadResultDialog {

    private ObjectLoadResultDialog() {
    }

    static void show(Dialogs dialogs, MessageBundle messages, String header, ObjectLoadResult result) {
        String summary = messages.formatMessage("loadSummary", result.rowsTotal(), result.created(),
                result.updated(), result.closed(), result.reopened(), result.errors());
        String rows = result.preview().stream()
                .map(row -> "%-9s %-14s %s%s".formatted(messages.getMessage("loadAction." + row.action()),
                        row.objectCode() == null ? "" : row.objectCode(),
                        row.objectName() == null ? "" : row.objectName(),
                        row.message() == null ? "" : "  — " + row.message()))
                .collect(Collectors.joining("\n"));
        Div content = new Div(new Paragraph(summary), new Pre(rows.isEmpty() ? messages.getMessage("noChanges") : rows));
        dialogs.createMessageDialog()
                .withHeader(header)
                .withContent(content)
                .withWidth("60em")
                .open();
    }
}
