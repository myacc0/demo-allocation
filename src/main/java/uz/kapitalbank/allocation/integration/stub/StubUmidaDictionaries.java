package uz.kapitalbank.allocation.integration.stub;

import org.springframework.stereotype.Component;
import uz.kapitalbank.allocation.integration.CodeName;
import uz.kapitalbank.allocation.integration.UmidaDictionaries;

import java.util.List;

@Component
public class StubUmidaDictionaries implements UmidaDictionaries {

    @Override
    public List<CodeName> domains() {
        return List.of(
                new CodeName("ATM", "Банкоматы"),
                new CodeName("FIXED_ASSETS", "Основные средства"),
                new CodeName("INTANGIBLE_ASSETS", "Нематериальные активы"),
                new CodeName("PAYMENTS", "Платежи"),
                new CodeName("REAL_ESTATE", "Недвижимость"));
    }

    @Override
    public List<CodeName> dataProducts() {
        return List.of(
                new CodeName("ATM_360", "ATM 360"),
                new CodeName("FA_REGISTER", "Реестр ОС и НМА"),
                new CodeName("P2P_TRANSACTIONS", "Транзакции P2P"));
    }
}
