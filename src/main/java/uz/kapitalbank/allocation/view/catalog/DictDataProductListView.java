package uz.kapitalbank.allocation.view.catalog;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.*;
import uz.kapitalbank.allocation.entity.dict.DictDataProduct;
import uz.kapitalbank.allocation.view.main.MainView;

@Route(value = "dict-data-products", layout = MainView.class)
@ViewController(id = "alloc_DictDataProduct.list")
@ViewDescriptor(path = "dict-data-product-list-view.xml")
@LookupComponent("dictDataProductsDataGrid")
@DialogMode(width = "64em")
public class DictDataProductListView extends StandardListView<DictDataProduct> {
}
