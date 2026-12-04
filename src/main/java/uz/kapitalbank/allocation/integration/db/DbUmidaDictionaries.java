package uz.kapitalbank.allocation.integration.db;

import io.jmix.core.UnconstrainedDataManager;
import org.springframework.stereotype.Component;
import uz.kapitalbank.allocation.entity.dict.DictDataDomain;
import uz.kapitalbank.allocation.entity.dict.DictDataProduct;
import uz.kapitalbank.allocation.integration.CodeName;
import uz.kapitalbank.allocation.integration.UmidaDictionaries;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Domains and data products from the dictionaries {@link DictDataDomain} and {@link DictDataProduct} of the
 * application database. Soft-deleted records are left out. The code of an item is the record's code, its name the
 * short name.
 * <p>
 * The dictionaries are read without the security of the current user: every user who edits an object group needs
 * them in its selects, whatever their roles allow them to open.
 */
@Component
public class DbUmidaDictionaries implements UmidaDictionaries {

    private final UnconstrainedDataManager dataManager;

    public DbUmidaDictionaries(UnconstrainedDataManager dataManager) {
        this.dataManager = dataManager;
    }

    @Override
    public List<CodeName> domains() {
        List<DictDataDomain> domains = dataManager.load(DictDataDomain.class)
                .query("select e from DictDataDomain e order by e.shortName")
                .list();
        return toCodeNames(domains, DictDataDomain::getCode, DictDataDomain::getShortName);
    }

    @Override
    public List<CodeName> dataProducts() {
        List<DictDataProduct> products = dataManager.load(DictDataProduct.class)
                .query("select e from DictDataProduct e order by e.shortName")
                .list();
        return toCodeNames(products, DictDataProduct::getCode, DictDataProduct::getShortName);
    }

    /** One item per code: the dictionaries do not keep codes unique, and a select needs them unique. */
    private static <E> List<CodeName> toCodeNames(List<E> records, Function<E, String> code, Function<E, String> name) {
        Map<String, CodeName> items = new LinkedHashMap<>();
        for (E record : records) {
            String itemCode = code.apply(record);
            String itemName = name.apply(record);
            items.putIfAbsent(itemCode, new CodeName(itemCode, itemName != null ? itemName : itemCode));
        }
        return List.copyOf(items.values());
    }
}
