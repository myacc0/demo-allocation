package uz.kapitalbank.allocation.service.starrockssync;

import io.jmix.core.UnconstrainedDataManager;
import org.springframework.stereotype.Service;
import uz.kapitalbank.allocation.dto.SyncResult;
import uz.kapitalbank.allocation.entity.starrockssync.TableSyncDirection;
import uz.kapitalbank.allocation.entity.starrockssync.TableSynchronizer;
import uz.kapitalbank.allocation.service.starrockssync.MainToStarrocksDynamicSynchronizer;
import uz.kapitalbank.allocation.service.starrockssync.StarrocksToMainDynamicSynchronizer;

import java.util.UUID;

@Service
public class TableDynamicSynchronizeManager {
    private final UnconstrainedDataManager dataManager;
    private final MainToStarrocksDynamicSynchronizer mainToStarrocksDynamicSynchronizer;
    private final StarrocksToMainDynamicSynchronizer starrocksToMainDynamicSynchronizer;

    public TableDynamicSynchronizeManager(
            UnconstrainedDataManager dataManager,
            MainToStarrocksDynamicSynchronizer mainToStarrocksDynamicSynchronizer,
            StarrocksToMainDynamicSynchronizer starrocksToMainDynamicSynchronizer
    ) {
        this.dataManager = dataManager;
        this.mainToStarrocksDynamicSynchronizer = mainToStarrocksDynamicSynchronizer;
        this.starrocksToMainDynamicSynchronizer = starrocksToMainDynamicSynchronizer;
    }

    public SyncResult sync(UUID id) {
        TableSynchronizer t = loadTableSynchronizer(id);
        if (TableSyncDirection.MAIN_TO_STARROCKS == t.getDirection()) {
            return mainToStarrocksDynamicSynchronizer.sync(t);
        } else if (TableSyncDirection.STARROCKS_TO_MAIN == t.getDirection()) {
            return starrocksToMainDynamicSynchronizer.sync(t);
        }
        throw new IllegalArgumentException("Unsupported direction: " + t.getDirection());
    }

    private TableSynchronizer loadTableSynchronizer(UUID id) {
        return dataManager.load(TableSynchronizer.class).id(id).one();
    }
}
