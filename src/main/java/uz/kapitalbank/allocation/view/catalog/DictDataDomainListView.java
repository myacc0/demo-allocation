package uz.kapitalbank.allocation.view.catalog;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.*;
import uz.kapitalbank.allocation.entity.dict.DictDataDomain;
import uz.kapitalbank.allocation.view.main.MainView;


@Route(value = "dict-data-domains", layout = MainView.class)
@ViewController(id = "alloc_DictDataDomain.list")
@ViewDescriptor(path = "dict-data-domain-list-view.xml")
@LookupComponent("dictDataDomainsDataGrid")
@DialogMode(width = "64em")
public class DictDataDomainListView extends StandardListView<DictDataDomain> {
}
