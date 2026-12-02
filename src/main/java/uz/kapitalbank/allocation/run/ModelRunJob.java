package uz.kapitalbank.allocation.run;

import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

public class ModelRunJob implements Job {

    static final String MODEL_ID = "modelId";

    @Autowired
    private CalcRunQueue queue;

    @Override
    public void execute(JobExecutionContext context) {
        queue.enqueueScheduledModel(UUID.fromString(context.getMergedJobDataMap().getString(MODEL_ID)));
    }
}
