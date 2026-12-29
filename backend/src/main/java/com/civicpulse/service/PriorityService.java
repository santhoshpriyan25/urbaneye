package com.civicpulse.service;

import com.civicpulse.entity.ImpactLevel;
import com.civicpulse.entity.Priority;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Transparent rule-based priority.
 *
 * score = severity (category weight 1-5) x 10
 *       + impact (1-4) x 8
 *       + nearby similar open reports x 5     (max 20)
 *       + "me too" supporters x 5             (max 20)
 *       + 15 if the SLA deadline has passed
 *       + age: +5 per 3 days open             (max 20)
 *
 *  score >= 70 CRITICAL, >= 50 HIGH, >= 30 MEDIUM, else LOW
 */
@Service
public class PriorityService {
    public static final int OVERDUE_POINTS = 15;

    public record Result(Priority priority, int score, String reason) {}

    public Result calculate(int severityWeight, ImpactLevel impact, int nearbySimilar, Instant createdAt, Instant now) {
        return calculate(severityWeight, impact, nearbySimilar, 0, false, createdAt, now);
    }

    public Result calculate(int severityWeight, ImpactLevel impact, int nearbySimilar, int supporters,
                            boolean overdue, Instant createdAt, Instant now) {
        int severity = clamp(severityWeight, 1, 5) * 10;
        int impactPts = (impact == null ? ImpactLevel.INDIVIDUAL : impact).getWeight() * 8;
        int clusterPts = Math.min(Math.max(nearbySimilar, 0) * 5, 20);
        int supportPts = Math.min(Math.max(supporters, 0) * 5, 20);
        int overduePts = overdue ? OVERDUE_POINTS : 0;
        long days = createdAt == null ? 0 : Math.max(0, Duration.between(createdAt, now).toDays());
        int agePts = (int) Math.min((days / 3) * 5, 20);
        int score = severity + impactPts + clusterPts + supportPts + overduePts + agePts;

        List<String> parts = new ArrayList<>();
        parts.add("severity " + severity);
        parts.add("impact " + impactPts);
        parts.add("nearby reports " + clusterPts);
        if (supportPts > 0) parts.add("supporters " + supportPts);
        if (overduePts > 0) parts.add("overdue " + overduePts);
        parts.add("age " + agePts + " (" + days + " days)");
        String reason = String.join(" + ", parts) + " = " + score;
        return new Result(toPriority(score), score, reason);
    }

    public static Priority toPriority(int score) {
        if (score >= 70) return Priority.CRITICAL;
        if (score >= 50) return Priority.HIGH;
        if (score >= 30) return Priority.MEDIUM;
        return Priority.LOW;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
