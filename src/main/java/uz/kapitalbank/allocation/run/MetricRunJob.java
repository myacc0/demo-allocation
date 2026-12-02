package uz.kapitalbank.allocation.run;

import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

public class MetricRunJob implements Job {

    static final String METRIC_ID = "metricId";

    @Autowired
    private CalcRunQueue queue;

    @Override
    public void execute(JobExecutionContext context) {
        queue.enqueueScheduledMetric(UUID.fromString(context.getMergedJobDataMap().getString(METRIC_ID)));
    }
}
