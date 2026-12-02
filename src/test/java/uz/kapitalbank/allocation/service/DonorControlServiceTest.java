package uz.kapitalbank.allocation.service;

import io.jmix.core.DataManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import uz.kapitalbank.allocation.entity.AllocObject;
import uz.kapitalbank.allocation.entity.FillMode;
import uz.kapitalbank.allocation.entity.LinkType;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.entity.ObjectLink;
import uz.kapitalbank.allocation.entity.SubjectLink;
import uz.kapitalbank.allocation.entity.SubjectRole;
import uz.kapitalbank.allocation.entity.SubjectType;
import uz.kapitalbank.allocation.entity.WeightMode;
import uz.kapitalbank.allocation.test_support.AuthenticatedAsAdmin;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ExtendWith(AuthenticatedAsAdmin.class)
@ActiveProfiles("test")
class DonorControlServiceTest {

    static final LocalDate START = LocalDate.of(2025, 1, 1);
    static final LocalDate CONTROL_DATE = LocalDate.of(2026, 10, 15);

    @Autowired
    DataManager dataManager;
    @Autowired
    DonorControlService donorControlService;
    @Autowired
    LinkOverlapChecker linkOverlapChecker;
    @Autowired
    ObjectGroupHierarchy hierarchy;

    ObjectGroup folder;
    ObjectGroup donors;
    AllocObject donor;
    AllocObject receiver;
    AllocObject otherReceiver;

    @BeforeEach
    void setUp() {
        folder = saveGroup("FOLDER", null, FillMode.FOLDER);
        donors = saveGroup("DONORS", folder, FillMode.MANUAL);
        ObjectGroup receivers = saveGroup("RECEIVERS", null, FillMode.MANUAL);
        donor = saveObject(donors, "D1");
        receiver = saveObject(receivers, "R1");
        otherReceiver = saveObject(receivers, "R2");
    }

    @Test
    void fixedLinkBelowHundredLeavesRest() {
        ObjectLink link = saveLink(donor, null, receiver, WeightMode.FIXED_PCT, "60");

        DonorControl control = donorControlService.byLink(CONTROL_DATE).get(link.getId());

        assertThat(control.status()).isEqualTo(DonorControl.Status.UNDER);
        assertThat(control.deviationPct()).isEqualByComparingTo("40");
    }

    @Test
    void groupLinkCountsForObjectsOfNestedGroups() {
        ObjectLink own = saveLink(donor, null, receiver, WeightMode.FIXED_PCT, "60");
        saveLink(null, folder, otherReceiver, WeightMode.EQUAL, null);

        DonorControl control = donorControlService.byLink(CONTROL_DATE).get(own.getId());

        assertThat(control.status()).isEqualTo(DonorControl.Status.OVER);
        assertThat(control.totalPct()).isEqualByComparingTo("160");
    }

    @Test
    void editedLinkReplacesItsStoredVersion() {
        ObjectLink link = saveLink(donor, null, receiver, WeightMode.FIXED_PCT, "60");
        saveLink(donor, null, otherReceiver, WeightMode.FIXED_PCT, "30");
        link.setWeightPct(new BigDecimal("70"));

        DonorControl control = donorControlService.forLink(link, CONTROL_DATE);

        assertThat(control.status()).isEqualTo(DonorControl.Status.OK);
    }

    @Test
    void closedLinkIsIgnored() {
        ObjectLink closed = saveLink(donor, null, receiver, WeightMode.FIXED_PCT, "60");
        closed.setEndDate(LocalDate.of(2025, 12, 31));
        dataManager.save(closed);
        ObjectLink current = saveLink(donor, null, otherReceiver, WeightMode.EQUAL, null);

        DonorControl control = donorControlService.byLink(CONTROL_DATE).get(current.getId());

        assertThat(control.status()).isEqualTo(DonorControl.Status.OK);
    }

    @Test
    void subjectLinksOfOneSubjectAddUp() {
        String subject = "DEP_" + System.nanoTime();
        SubjectLink first = dataManager.save(newSubjectLink(subject, receiver, WeightMode.FIXED_PCT, "60"));
        dataManager.save(newSubjectLink("OTHER_" + System.nanoTime(), receiver, WeightMode.EQUAL, null));

        DonorControl stored = donorControlService.bySubjectLink(CONTROL_DATE).get(first.getId());
        assertThat(stored.status()).isEqualTo(DonorControl.Status.UNDER);
        assertThat(stored.deviationPct()).isEqualByComparingTo("40");

        SubjectLink added = newSubjectLink(subject, otherReceiver, WeightMode.FIXED_PCT, "50");
        DonorControl edited = donorControlService.forSubjectLink(added, CONTROL_DATE);
        assertThat(edited.status()).isEqualTo(DonorControl.Status.OVER);
        assertThat(edited.totalPct()).isEqualByComparingTo("110");
    }

    @Test
    void sameDonorAndReceiverInOverlappingPeriodIsDuplicate() {
        ObjectLink stored = saveLink(donor, null, receiver, WeightMode.FIXED_PCT, "60");
        ObjectLink duplicate = newLink(donor, null, receiver, WeightMode.EQUAL, null);
        duplicate.setStartDate(LocalDate.of(2026, 1, 1));

        assertThat(linkOverlapChecker.hasOverlappingDuplicate(duplicate)).isTrue();

        stored.setEndDate(LocalDate.of(2025, 12, 31));
        dataManager.save(stored);
        assertThat(linkOverlapChecker.hasOverlappingDuplicate(duplicate)).isFalse();
    }

    @Test
    void hierarchyCountsActiveObjectsOfNestedGroups() {
        AllocObject closed = saveObject(donors, "D2");
        closed.setEndDate(LocalDate.of(2025, 12, 31));
        dataManager.save(closed);

        assertThat(hierarchy.countActiveObjects(folder.getId(), CONTROL_DATE)).isEqualTo(1);
        assertThat(hierarchy.withAncestors(donors.getId())).containsExactly(donors.getId(), folder.getId());
    }

    private ObjectGroup saveGroup(String code, ObjectGroup parent, FillMode fillMode) {
        ObjectGroup group = dataManager.create(ObjectGroup.class);
        group.setGroupCode(code + "_" + System.nanoTime());
        group.setGroupName(code);
        group.setParent(parent);
        group.setFillMode(fillMode);
        group.setStartDate(START);
        return dataManager.save(group);
    }

    private AllocObject saveObject(ObjectGroup group, String code) {
        AllocObject object = dataManager.create(AllocObject.class);
        object.setObjectGroup(group);
        object.setObjectCode(code);
        object.setObjectName(code);
        object.setStartDate(START);
        return dataManager.save(object);
    }

    private ObjectLink saveLink(AllocObject fromObject, ObjectGroup fromGroup, AllocObject toObject,
                                WeightMode mode, String pct) {
        return dataManager.save(newLink(fromObject, fromGroup, toObject, mode, pct));
    }

    private ObjectLink newLink(AllocObject fromObject, ObjectGroup fromGroup, AllocObject toObject,
                               WeightMode mode, String pct) {
        ObjectLink link = dataManager.create(ObjectLink.class);
        link.setLinkType(dataManager.load(LinkType.class)
                .query("select e from LinkType e where e.code = 'OBJECT_OBJECT'").one());
        link.setFromObject(fromObject);
        link.setFromGroup(fromGroup);
        link.setToObject(toObject);
        link.setWeightMode(mode);
        link.setWeightPct(pct == null ? null : new BigDecimal(pct));
        link.setStartDate(START);
        return link;
    }

    private SubjectLink newSubjectLink(String subjectCode, AllocObject toObject, WeightMode mode, String pct) {
        SubjectLink link = dataManager.create(SubjectLink.class);
        link.setSubjectType(SubjectType.DEPARTMENT);
        link.setSubjectCode(subjectCode);
        link.setSubjectName(subjectCode);
        link.setRole(dataManager.load(SubjectRole.class).query("e.roleCode = 'back_office'").one());
        link.setToObject(toObject);
        link.setWeightMode(mode);
        link.setWeightPct(pct == null ? null : new BigDecimal(pct));
        link.setStartDate(START);
        return link;
    }
}
