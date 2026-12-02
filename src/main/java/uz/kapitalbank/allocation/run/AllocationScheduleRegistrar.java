package uz.kapitalbank.allocation.run;

import io.jmix.core.Messages;
import io.jmix.core.TimeSource;
import io.jmix.core.UnconstrainedDataManager;
import io.jmix.core.event.EntityChangedEvent;
import io.jmix.core.security.SystemAuthenticator;
import org.quartz.CronExpression;
import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.TriggerBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.util.StringUtils;
import uz.kapitalbank.allocation.entity.AllocModel;
import uz.kapitalbank.allocation.entity.FillMode;
import uz.kapitalbank.allocation.entity.Metric;
import uz.kapitalbank.allocation.entity.ModelStatus;
import uz.kapitalbank.allocation.entity.ObjectGroup;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Keeps Quartz in line with the allocation settings: the queue poller and one load job per automatic group.
 */
@Component
public class AllocationScheduleRegistrar {

    private static final Logger log = LoggerFactory.getLogger(AllocationScheduleRegistrar.class);
    private static final String JOB_GROUP = "allocation";
    private static final JobKey QUEUE_JOB = JobKey.jobKey("calcRunQueue", JOB_GROUP);
    private static final int QUEUE_POLL_SECONDS = 10;

    private final Scheduler scheduler;
    private final UnconstrainedDataManager dataManager;
    private final CalcRunQueue queue;
    private final SystemAuthenticator systemAuthenticator;
    private final TimeSource timeSource;
    private final Messages messages;
    private final boolean enabled;

    public AllocationScheduleRegistrar(Scheduler scheduler, UnconstrainedDataManager dataManager, CalcRunQueue queue,
                                       SystemAuthenticator systemAuthenticator, TimeSource timeSource,
                                       Messages messages,
                                       @Value("${allocation.scheduler.enabled:true}") boolean enabled) {
        this.scheduler = scheduler;
        this.dataManager = dataManager;
        this.queue = queue;
        this.systemAuthenticator = systemAuthenticator;
        this.timeSource = timeSource;
        this.messages = messages;
        this.enabled = enabled;
    }

    @EventListener
    public void onApplicationReady(ApplicationReadyEvent event) {
        if (!enabled) {
            return;
        }
        systemAuthenticator.runWithSystem(() -> {
            queue.failInterrupted(messages.getMessage(AllocationScheduleRegistrar.class, "runInterrupted"));
            replaceJob(QUEUE_JOB, JobBuilder.newJob(CalcRunQueueJob.class).withIdentity(QUEUE_JOB),
                    TriggerBuilder.newTrigger().withSchedule(SimpleScheduleBuilder.simpleSchedule()
                            .withIntervalInSeconds(QUEUE_POLL_SECONDS).repeatForever()));
            dataManager.load(ObjectGroup.class).all().list().forEach(this::syncGroupSchedule);
            dataManager.load(AllocModel.class).all().list().forEach(this::syncModelSchedule);
            dataManager.load(Metric.class).all().list().forEach(this::syncMetricSchedule);
        });
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onObjectGroupChanged(EntityChangedEvent<ObjectGroup> event) {
        if (!enabled) {
            return;
        }
        UUID groupId = (UUID) event.getEntityId().getValue();
        systemAuthenticator.runWithSystem(() -> {
            Optional<ObjectGroup> group = dataManager.load(ObjectGroup.class).id(groupId).optional();
            if (group.isPresent()) {
                syncGroupSchedule(group.get());
            } else {
                deleteJob(groupJobKey(groupId));
            }
        });
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onModelChanged(EntityChangedEvent<AllocModel> event) {
        if (!enabled) {
            return;
        }
        UUID modelId = (UUID) event.getEntityId().getValue();
        systemAuthenticator.runWithSystem(() -> {
            Optional<AllocModel> model = dataManager.load(AllocModel.class).id(modelId).optional();
            if (model.isPresent()) {
                syncModelSchedule(model.get());
            } else {
                deleteJob(modelJobKey(modelId));
            }
        });
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onMetricChanged(EntityChangedEvent<Metric> event) {
        if (!enabled) {
            return;
        }
        UUID metricId = (UUID) event.getEntityId().getValue();
        systemAuthenticator.runWithSystem(() -> {
            Optional<Metric> metric = dataManager.load(Metric.class).id(metricId).optional();
            if (metric.isPresent()) {
                syncMetricSchedule(metric.get());
            } else {
                deleteJob(metricJobKey(metricId));
            }
        });
    }

    private void syncMetricSchedule(Metric metric) {
        JobKey jobKey = metricJobKey(metric.getId());
        boolean scheduled = Boolean.TRUE.equals(metric.getActive())
                && StringUtils.hasText(metric.getScheduleCron())
                && CronExpression.isValidExpression(metric.getScheduleCron());
        if (!scheduled) {
            deleteJob(jobKey);
            return;
        }
        replaceJob(jobKey,
                JobBuilder.newJob(MetricRunJob.class).withIdentity(jobKey)
                        .withDescription(metric.getMetricName())
                        .usingJobData(MetricRunJob.METRIC_ID, metric.getId().toString()),
                TriggerBuilder.newTrigger().withSchedule(CronScheduleBuilder.cronSchedule(metric.getScheduleCron())));
    }

    private void syncModelSchedule(AllocModel model) {
        JobKey jobKey = modelJobKey(model.getId());
        boolean scheduled = model.getStatus() == ModelStatus.ACTIVE
                && StringUtils.hasText(model.getScheduleCron())
                && CronExpression.isValidExpression(model.getScheduleCron());
        if (!scheduled) {
            deleteJob(jobKey);
            return;
        }
        replaceJob(jobKey,
                JobBuilder.newJob(ModelRunJob.class).withIdentity(jobKey)
                        .withDescription(model.getModelName())
                        .usingJobData(ModelRunJob.MODEL_ID, model.getId().toString()),
                TriggerBuilder.newTrigger().withSchedule(CronScheduleBuilder.cronSchedule(model.getScheduleCron())));
    }

    private void syncGroupSchedule(ObjectGroup group) {
        JobKey jobKey = groupJobKey(group.getId());
        if (!isScheduled(group)) {
            deleteJob(jobKey);
            return;
        }
        replaceJob(jobKey,
                JobBuilder.newJob(ObjectGroupLoadJob.class).withIdentity(jobKey)
                        .withDescription(group.getGroupName())
                        .usingJobData(ObjectGroupLoadJob.GROUP_ID, group.getId().toString()),
                TriggerBuilder.newTrigger().withSchedule(CronScheduleBuilder.cronSchedule(group.getScheduleCron())));
    }

    private boolean isScheduled(ObjectGroup group) {
        LocalDate today = timeSource.now().toLocalDate();
        return group.getFillMode() == FillMode.AUTO
                && StringUtils.hasText(group.getScheduleCron())
                && CronExpression.isValidExpression(group.getScheduleCron())
                && (group.getEndDate() == null || !group.getEndDate().isBefore(today));
    }

    private void replaceJob(JobKey jobKey, JobBuilder job, TriggerBuilder<?> trigger) {
        try {
            scheduler.deleteJob(jobKey);
            scheduler.scheduleJob(job.build(),
                    trigger.withIdentity(jobKey.getName(), jobKey.getGroup()).forJob(jobKey).build());
        } catch (SchedulerException e) {
            log.error("Cannot schedule job {}", jobKey, e);
        }
    }

    private void deleteJob(JobKey jobKey) {
        try {
            scheduler.deleteJob(jobKey);
        } catch (SchedulerException e) {
            log.error("Cannot delete job {}", jobKey, e);
        }
    }

    private static JobKey metricJobKey(UUID metricId) {
        return JobKey.jobKey("metricRun-" + metricId, JOB_GROUP);
    }

    private static JobKey modelJobKey(UUID modelId) {
        return JobKey.jobKey("modelRun-" + modelId, JOB_GROUP);
    }

    private static JobKey groupJobKey(UUID groupId) {
        return JobKey.jobKey("objectLoad-" + groupId, JOB_GROUP);
    }
}
