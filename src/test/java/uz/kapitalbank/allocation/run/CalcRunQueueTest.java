package uz.kapitalbank.allocation.run;

import io.jmix.core.DataManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uz.kapitalbank.allocation.entity.CalcRun;
import uz.kapitalbank.allocation.entity.FillMode;
import uz.kapitalbank.allocation.entity.ObjectGroup;
import uz.kapitalbank.allocation.entity.RunStatus;
import uz.kapitalbank.allocation.entity.TriggerType;
import uz.kapitalbank.allocation.integration.SqlQueryException;
import uz.kapitalbank.allocation.integration.SqlQueryResult;
import uz.kapitalbank.allocation.integration.SqlQueryRunner;
import uz.kapitalbank.allocation.test_support.AuthenticatedAsAdmin;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
@ExtendWith(AuthenticatedAsAdmin.class)
@ActiveProfiles("test")
class CalcRunQueueTest {

    @Autowired
    DataManager dataManager;
    @Autowired
    CalcRunQueue queue;
    @Autowired
    CalcRunWorker worker;
    @MockitoBean
    SqlQueryRunner sqlQueryRunner;

    ObjectGroup group;

    @BeforeEach
    void setUp() {
        worker.processQueue();
        group = dataManager.create(ObjectGroup.class);
        group.setGroupCode("QUEUE_" + System.nanoTime());
        group.setGroupName("Группа для очереди");
        group.setFillMode(FillMode.AUTO);
        group.setLoadSql("select 1");
        group.setScheduleCron("0 0 6 * * ?");
        group = dataManager.save(group);
        when(sqlQueryRunner.run(any())).thenReturn(new SqlQueryResult(
                List.of("object_code", "object_name"),
                List.of(Map.of("object_code", "A", "object_name", "Объект A"),
                        Map.of("object_code", "B", "object_name", "Объект B")),
                "select 1"));
    }

    @Test
    void runIsQueuedFirstAndGetsSystemCode() {
        CalcRun run = queue.enqueueObjectLoad(group, TriggerType.MANUAL, "admin");

        assertThat(run.getStatus()).isEqualTo(RunStatus.QUEUED);
        assertThat(run.getSysCode()).matches("ALR-\\d{6}");
        assertThat(objectCount()).isZero();
    }

    @Test
    void sameGroupIsNotQueuedTwice() {
        CalcRun first = queue.enqueueObjectLoad(group, TriggerType.MANUAL, "admin");
        CalcRun second = queue.enqueueObjectLoad(group, TriggerType.SCHEDULE, CalcRunQueue.SCHEDULER_USER);

        assertThat(second).isEqualTo(first);
    }

    @Test
    void workerLoadsObjectsAndRecordsCounters() {
        CalcRun run = queue.enqueueObjectLoad(group, TriggerType.MANUAL, "admin");

        assertThat(worker.processQueue()).isEqualTo(1);

        CalcRun finished = reload(run);
        assertThat(finished.getStatus()).isEqualTo(RunStatus.SUCCESS);
        assertThat(finished.getRowsTotal()).isEqualTo(2);
        assertThat(finished.getRowsNew()).isEqualTo(2);
        assertThat(finished.getExecutedSql()).isEqualTo("select 1");
        assertThat(finished.getStartedAt()).isNotNull();
        assertThat(finished.getFinishedAt()).isNotNull();
        assertThat(objectCount()).isEqualTo(2);
    }

    @Test
    void failedQueryFailsRunAndKeepsQueueWorking() {
        when(sqlQueryRunner.run(any())).thenThrow(new SqlQueryException("нет такой таблицы"));
        CalcRun failing = queue.enqueueObjectLoad(group, TriggerType.MANUAL, "admin");

        worker.processQueue();

        CalcRun failed = reload(failing);
        assertThat(failed.getStatus()).isEqualTo(RunStatus.FAILED);
        assertThat(failed.getErrorText()).contains("нет такой таблицы");
        assertThat(queue.enqueueObjectLoad(group, TriggerType.MANUAL, "admin")).isNotEqualTo(failing);
    }

    @Test
    void queuedRunWaitsWhileItsGroupIsRunning() {
        CalcRun running = queue.enqueueObjectLoad(group, TriggerType.MANUAL, "admin");
        assertThat(queue.claimNext()).contains(running);
        CalcRun waiting = dataManager.create(CalcRun.class);
        waiting.setRunKind(running.getRunKind());
        waiting.setObjectGroup(group);
        waiting.setStatus(RunStatus.QUEUED);
        waiting.setTriggerType(TriggerType.MANUAL);
        waiting.setStartedBy("admin");
        waiting.setQueuedAt(running.getQueuedAt().plusSeconds(1));
        dataManager.save(waiting);

        assertThat(queue.claimNext()).isEmpty();

        queue.finish(reload(running), RunStatus.SUCCESS, null);
        assertThat(queue.claimNext()).contains(waiting);
        queue.finish(reload(waiting), RunStatus.SUCCESS, null);
    }

    @Test
    void interruptedRunsAreFailed() {
        CalcRun run = queue.enqueueObjectLoad(group, TriggerType.MANUAL, "admin");
        queue.claimNext();

        queue.failInterrupted("прервано");

        assertThat(reload(run).getStatus()).isEqualTo(RunStatus.FAILED);
    }

    private CalcRun reload(CalcRun run) {
        return dataManager.load(CalcRun.class).id(run.getId()).one();
    }

    private long objectCount() {
        return dataManager.loadValue("select count(e) from AllocObject e where e.objectGroup = :group", Long.class)
                .parameter("group", group)
                .one();
    }
}
