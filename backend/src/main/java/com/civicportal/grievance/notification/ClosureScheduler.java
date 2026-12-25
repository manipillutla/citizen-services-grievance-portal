package com.civicportal.grievance.notification;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.slf4j.LoggerFactory;
@Component
@ConditionalOnProperty(name="app.closure.scheduler-enabled",havingValue="true",matchIfMissing=true)
public class ClosureScheduler {
    private final ClosureService closure;
    public ClosureScheduler(ClosureService closure){this.closure=closure;}
    @Scheduled(initialDelayString="${app.closure.initial-delay-ms:60000}",fixedDelayString="${app.closure.scan-delay-ms:60000}")
    public void scan(){for(var id:closure.pending())try{closure.process(id);}catch(RuntimeException e){LoggerFactory.getLogger(getClass()).warn("Closure evaluation failed for complaint {}",id,e);}}
}
