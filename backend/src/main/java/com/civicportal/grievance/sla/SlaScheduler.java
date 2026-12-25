package com.civicportal.grievance.sla;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.util.UUID;

/** Bounded scans and per-complaint transactions. Unique cycle events and complaint row locks make retries safe. */
@Component
@ConditionalOnProperty(name="app.sla.scheduler-enabled",havingValue="true",matchIfMissing=true)
public class SlaScheduler {
    private static final Logger log=LoggerFactory.getLogger(SlaScheduler.class);
    private final SlaService service;
    public SlaScheduler(SlaService service){this.service=service;}
    @Scheduled(initialDelayString="${app.sla.initial-delay-ms:15000}",fixedDelayString="${app.sla.scan-delay-ms:60000}")
    public void scan(){
        for(UUID id:service.pending()) try{service.process(id);}catch(RuntimeException failure){
            log.warn("SLA evaluation failed for complaint id {}",id,failure);
        }
    }
}
