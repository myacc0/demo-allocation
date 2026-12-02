package uz.kapitalbank.allocation.integration.stub;

import org.springframework.stereotype.Component;
import uz.kapitalbank.allocation.entity.SubjectType;
import uz.kapitalbank.allocation.integration.CodeName;
import uz.kapitalbank.allocation.integration.OrgStructureProvider;

import java.util.List;

@Component
public class StubOrgStructureProvider implements OrgStructureProvider {

    private static final List<CodeName> DEPARTMENTS = List.of(
            new CodeName("RETAIL_DEPT", "Департамент розничного бизнеса"),
            new CodeName("PAYMENT_SYSTEMS", "Департамент платёжных систем"),
            new CodeName("CARD_BACK", "Департамент карточного бэк-офиса"),
            new CodeName("IT_DEPT", "Департамент информационных технологий"),
            new CodeName("ACCOUNTING", "Департамент бухгалтерского учёта и отчётности"),
            new CodeName("AHD", "Административно-хозяйственный департамент"));

    private static final List<CodeName> EMPLOYEES = List.of(
            new CodeName("E-10001", "Рубцова Диана"),
            new CodeName("E-10002", "Каримов Азиз"),
            new CodeName("E-10003", "Юсупова Нигора"));

    @Override
    public List<CodeName> subjects(SubjectType type) {
        return type == SubjectType.EMPLOYEE ? EMPLOYEES : DEPARTMENTS;
    }
}
