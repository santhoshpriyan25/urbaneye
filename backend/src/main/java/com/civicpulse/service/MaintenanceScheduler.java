package com.civicpulse.service;

import com.civicpulse.dto.ComplaintDtos.MaintenanceResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Runs the accountability job: SLA deadlines, overdue escalation, auto-close of unverified resolutions. */
@Component
public class MaintenanceScheduler {
    private static final Logger log = LoggerFactory.getLogger(MaintenanceScheduler.class);
    private final ComplaintService service;

    public MaintenanceScheduler(ComplaintService service) {
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${app.maintenance.interval-ms:300000}", initialDelay = 20_000)
    public void run() {
        MaintenanceResult r = service.runMaintenance();
        if (r.newlyOverdue() + r.autoClosed() + r.backfilled() > 0) {
            log.info("Accountability check: {} deadlines backfilled, {} newly overdue, {} auto-closed, {} re-scored",
                    r.backfilled(), r.newlyOverdue(), r.autoClosed(), r.rescored());
        }
    }
}
