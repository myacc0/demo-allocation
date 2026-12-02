package uz.kapitalbank.allocation.run;

import io.jmix.core.security.Authenticated;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import uz.kapitalbank.allocation.engine.AllocationEngine;
import uz.kapitalbank.allocation.engine.ModelRunResult;
import uz.kapitalbank.allocation.entity.CalcRun;
import uz.kapitalbank.allocation.entity.RunStatus;
import uz.kapitalbank.allocation.metric.MetricCalcResult;
import uz.kapitalbank.allocation.metric.MetricCalculator;
import uz.kapitalbank.allocation.service.ObjectGroupLoader;
import uz.kapitalbank.allocation.service.ObjectLoadResult;

import java.util.Objects;
import java.util.Optional;

/**
 * Executes queued calculation runs one by one.
 */
@Service
public class CalcRunWorker {

    private static final Logger log = LoggerFactory.getLogger(CalcRunWorker.class);

    private final CalcRunQueue queue;
    private final ObjectGroupLoader objectGroupLoader;
    private final MetricCalculator metricCalculator;
    private final AllocationEngine allocationEngine;

    public CalcRunWorker(CalcRunQueue queue, ObjectGroupLoader objectGroupLoader, MetricCalculator metricCalculator,
                         AllocationEngine allocationEngine) {
        this.queue = queue;
        this.objectGroupLoader = objectGroupLoader;
        this.metricCalculator = metricCalculator;
        this.allocationEngine = allocationEngine;
    }

    /**
     * Executes all runs that can be started now.
     *
     * @return number of executed runs
     */
    @Authenticated
    public int processQueue() {
        int processed = 0;
        Optional<CalcRun> next = queue.claimNext();
        while (next.isPresent()) {
            execute(next.get());
            processed++;
            next = queue.claimNext();
        }
        return processed;
    }

    private void execute(CalcRun run) {
        try {
            Outcome outcome = switch (run.getRunKind()) {
                case OBJECT_LOAD -> loadObjects(run);
                case METRIC -> calculateMetric(run);
                case MODEL -> calculateModel(run);
            };
            queue.finish(run, outcome.status, outcome.message);
        } catch (RuntimeException e) {
            log.warn("Calculation run {} failed", run.getSysCode(), e);
            queue.finish(run, RunStatus.FAILED, e.getMessage());
        }
    }

    private Outcome loadObjects(CalcRun run) {
        ObjectLoadResult result = objectGroupLoader.load(run.getObjectGroup());
        run.setRowsTotal((long) result.rowsTotal());
        run.setRowsNew((long) result.created());
        run.setRowsUpdated((long) result.updated() + result.reopened());
        run.setRowsClosed((long) result.closed());
        run.setRowsError((long) result.errors());
        run.setExecutedSql(result.executedSql());
        return new Outcome(RunStatus.SUCCESS, null);
    }

    private Outcome calculateMetric(CalcRun run) {
        MetricCalcResult result = metricCalculator.calculate(run.getMetric(), run.getPeriodStart(),
                run.getPeriodEnd(), run);
        run.setRowsTotal((long) result.rowsTotal());
        run.setRowsNew((long) result.rowsValid());
        run.setRowsError((long) result.rowsError());
        run.setExecutedSql(result.executedSql());
        return new Outcome(RunStatus.SUCCESS, null);
    }

    private Outcome calculateModel(CalcRun run) {
        ModelRunResult result = allocationEngine.run(run);
        run.setRowsTotal(result.resultRows());
        run.setRowsNew(result.resultRows());
        if (!result.controlFailed()) {
            return new Outcome(RunStatus.SUCCESS, null);
        }
        String message = result.steps().stream()
                .map(ModelRunResult.StepOutcome::message)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        return new Outcome(RunStatus.CONTROL_FAILED, message);
    }

    private record Outcome(RunStatus status, @Nullable String message) {
    }
}
