package com.civicpulse.service;

import com.civicpulse.entity.*;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DashboardServiceTest {

    private static Complaint resolved(Boolean verified, boolean breached, Integer rating, boolean reopenedBefore) {
        Complaint c = new Complaint();
        c.setStatus(ComplaintStatus.RESOLVED);
        c.setCitizenVerified(verified);
        c.setSlaBreached(breached);
        c.setCreatedAt(Instant.now());
        User u = new User();
        u.setRole(Role.ADMIN);
        c.addUpdate(ComplaintUpdate.of(ComplaintStatus.IN_PROGRESS, ComplaintStatus.RESOLVED, null, u));
        if (rating != null) {
            ComplaintFeedback f = new ComplaintFeedback();
            f.setConfirmed(true);
            f.setRating(rating);
            c.addFeedback(f);
        }
        if (reopenedBefore) {
            ComplaintFeedback f = new ComplaintFeedback();
            f.setConfirmed(false);
            c.addFeedback(f);
        }
        return c;
    }

    @Test
    void metricsAndScore() {
        List<Complaint> list = List.of(
                resolved(true, false, 5, false),
                resolved(true, true, 3, true),
                resolved(null, false, null, false),
                resolved(null, false, null, false));
        assertThat(DashboardService.verifiedRate(list)).isEqualTo(50.0);
        assertThat(DashboardService.slaCompliance(list)).isEqualTo(75.0);
        assertThat(DashboardService.reopenRate(list)).isEqualTo(25.0);
        assertThat(DashboardService.avgRating(list)).isEqualTo(4.0);
        // 75*40 + 50*25 + 75*20 + 80*15 = 6950 / 100 = 69.5 -> 70
        Integer score = DashboardService.score(75.0, 50.0, 25.0, 4.0);
        assertThat(score).isEqualTo(70);
        assertThat(DashboardService.grade(score)).isEqualTo("B");
    }

    @Test
    void noDataGivesNoScore() {
        assertThat(DashboardService.verifiedRate(List.of())).isNull();
        assertThat(DashboardService.score(null, null, null, null)).isNull();
        assertThat(DashboardService.grade(null)).isEqualTo("N/A");
        // only SLA data: score equals SLA compliance
        assertThat(DashboardService.score(90.0, null, null, null)).isEqualTo(90);
    }
}
