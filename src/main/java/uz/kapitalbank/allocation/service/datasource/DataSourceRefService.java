package uz.kapitalbank.allocation.service.datasource;

import io.jmix.core.Messages;
import io.jmix.core.Stores;
import io.jmix.core.UnconstrainedDataManager;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import uz.kapitalbank.allocation.entity.system.DataSourceRef;

import java.util.*;

/**
 * The data stores a query of the data quality module or of a report can run in, and the names users see for them
 * (the dictionary {@link DataSourceRef}). The stores are those of the properties: {@code main} first, then
 * {@code jmix.core.additional-stores} in their order; a record of the dictionary for a store that is not
 * configured gives it no place in a select.
 *
 * <p>The dictionary is read without the security of the current user: a name of a store is no secret, and every
 * user who meets a store in a select or a column needs it, whatever their roles allow them to open.
 */
@Service
public class DataSourceRefService {

    /** The caption of the main store of the report add-on, in its bands tab. */
    private static final String MAIN_CAPTION_KEY = "io.jmix.reportsflowui.view.report/bandsTab.dataSet.dataStoreMain";

    private final Stores stores;
    private final UnconstrainedDataManager dataManager;
    private final Messages messages;

    public DataSourceRefService(Stores stores, UnconstrainedDataManager dataManager, Messages messages) {
        this.stores = stores;
        this.dataManager = dataManager;
        this.messages = messages;
    }

    /** The technical names of the configured stores, in the order of the properties: the main one first. */
    public List<String> getConfiguredDataSources() {
        List<String> dataSources = new ArrayList<>();
        dataSources.add(Stores.MAIN);
        dataSources.addAll(stores.getAdditional());
        return dataSources;
    }

    /**
     * The configured stores and their captions as of now. The stores are ordered by the sort order of their records,
     * ascending; the stores without one follow, in the order of the properties.
     */
    public DataSourceCaptions getCaptions() {
        List<DataSourceRef> refs = dataManager.load(DataSourceRef.class)
                .all()
                .list();
        Map<String, String> names = new HashMap<>();
        Map<String, Integer> sortOrders = new HashMap<>();
        for (DataSourceRef ref : refs) {
            if (StringUtils.hasText(ref.getName())) {
                names.put(ref.getCode(), ref.getName());
            }
            if (ref.getSortOrder() != null) {
                sortOrders.put(ref.getCode(), ref.getSortOrder());
            }
        }
        List<String> dataSources = getConfiguredDataSources();
        // a stable sort: the stores of one sort order, and those without one, keep the order of the properties
        dataSources.sort(Comparator.comparing(sortOrders::get, Comparator.nullsLast(Comparator.naturalOrder())));
        return new DataSourceCaptions(List.copyOf(dataSources), Map.copyOf(names),
                messages.getMessage(MAIN_CAPTION_KEY));
    }
}
