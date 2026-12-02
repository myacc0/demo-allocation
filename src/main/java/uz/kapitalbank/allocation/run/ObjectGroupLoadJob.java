package uz.kapitalbank.allocation.run;

import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

public class ObjectGroupLoadJob implements Job {

    static final String GROUP_ID = "groupId";

    @Autowired
    private CalcRunQueue queue;

    @Override
    public void execute(JobExecutionContext context) {
        queue.enqueueScheduledObjectLoad(UUID.fromString(context.getMergedJobDataMap().getString(GROUP_ID)));
    }
}
