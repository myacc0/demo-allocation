package uz.kapitalbank.allocation.integration;

import java.util.List;

/**
 * Dictionaries owned by ALLOCATION: domains and data products.
 */
public interface UmidaDictionaries {

    List<CodeName> domains();

    List<CodeName> dataProducts();
}
