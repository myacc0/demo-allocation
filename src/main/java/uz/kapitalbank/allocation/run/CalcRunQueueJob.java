package uz.kapitalbank.allocation.run;

import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;

@DisallowConcurrentExecution
public class CalcRunQueueJob implements Job {

    @Autowired
    private CalcRunWorker worker;

    @Override
    public void execute(JobExecutionContext context) {
        worker.processQueue();
    }
}
