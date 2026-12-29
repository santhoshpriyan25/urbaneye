package com.civicpulse.service;

import com.civicpulse.entity.Complaint;

import java.time.Duration;
import java.time.Instant;

/** Service-level-agreement helpers: every category has a target resolution time. */
public final class SlaService {
    private SlaService() {}

    /** Starts (or restarts, after a reopen) the SLA clock. */
    public static void startClock(Complaint c, Instant start) {
        c.setSlaStartAt(start);
        c.setDueAt(start.plus(Duration.ofMinutes(Math.max(1, c.getCategory().getSlaMinutes()))));
    }

    /** Recomputes the deadline after an admin changes the category SLA. */
    public static void recompute(Complaint c) {
        Instant start = c.getSlaStartAt() != null ? c.getSlaStartAt() : c.getCreatedAt();
        startClock(c, start);
    }

    public static boolean isOverdue(Complaint c, Instant now) {
        return c.isOverdue(now);
    }

    public static double hours(int minutes) {
        return Math.round(minutes / 60.0 * 100) / 100.0;
    }
}
