package uz.kapitalbank.allocation.view.catalog;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.*;
import uz.kapitalbank.allocation.entity.dict.DictDataDomainSteward;
import uz.kapitalbank.allocation.view.catalog.DictDataDomainStewardListFragment;
import uz.kapitalbank.allocation.view.main.MainView;

/**
 * Opened as a dialog from {@link DictDataDomainStewardListFragment}; the domain is set
 * by the fragment's create action and is not shown in the form.
 */
@Route(value = "dict-data-domain-stewards/:id", layout = MainView.class)
@ViewController(id = "alloc_DictDataDomainSteward.detail")
@ViewDescriptor(path = "dict-data-domain-steward-detail-view.xml")
@EditedEntityContainer("dictDataDomainStewardDc")
@DialogMode(width = "40em")
public class DictDataDomainStewardDetailView extends StandardDetailView<DictDataDomainSteward> {
}
