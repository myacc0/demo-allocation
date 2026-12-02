package uz.kapitalbank.allocation.service;

import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Outcome of loading an automatic object group.
 *
 * @param preview first rows with their actions, unchanged rows excluded
 */
public record ObjectLoadResult(int rowsTotal, int created, int updated, int closed, int reopened, int errors,
                               List<PreviewRow> preview, String executedSql) {

    /**
     * Row of the load preview.
     */
    public record PreviewRow(ObjectLoadAction action, @Nullable String objectCode, @Nullable String objectName,
                             @Nullable String message) {
    }
}
