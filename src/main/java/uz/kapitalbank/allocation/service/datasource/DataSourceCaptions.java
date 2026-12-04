package uz.kapitalbank.allocation.service.datasource;

import io.jmix.core.Stores;
import org.springframework.lang.Nullable;

import java.util.List;
import java.util.Map;

/**
 * The data stores of the application as users see them, read once: a view takes one when it opens and shows the
 * stores of its select and of its columns by it, so that a grid does not read the dictionary for every row.
 *
 * @param dataSources the technical names of the configured stores, in the order of the selects
 * @param names       the names of the dictionary by technical name, the configured stores and the others alike
 * @param mainCaption the caption of the main store when the dictionary names it not
 */
public record DataSourceCaptions(List<String> dataSources, Map<String, String> names, String mainCaption) {

    /**
     * The name of a store in the dictionary, otherwise its technical name; the main store without a record has the
     * caption the report add-on gives it.
     *
     * @return the caption, or an empty string for no store
     */
    public String caption(@Nullable String dataSource) {
        if (dataSource == null) {
            return "";
        }
        String name = names.get(dataSource);
        if (name != null) {
            return name;
        }
        return Stores.isMain(dataSource) ? mainCaption : dataSource;
    }
}
