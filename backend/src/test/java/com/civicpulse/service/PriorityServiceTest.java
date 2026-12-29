package com.civicpulse.service;

import com.civicpulse.entity.ImpactLevel;
import com.civicpulse.entity.Priority;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class PriorityServiceTest {
    private final PriorityService svc = new PriorityService();
    private final Instant now = Instant.parse("2026-12-22T00:00:00Z");

    @Test
    void lowSeverityIndividualIsLow() {
        var r = svc.calculate(1, ImpactLevel.INDIVIDUAL, 0, now, now);
        assertThat(r.score()).isEqualTo(18);
        assertThat(r.priority()).isEqualTo(Priority.LOW);
    }

    @Test
    void roadDamageOnStreetIsHigh() {
        var r = svc.calculate(4, ImpactLevel.STREET, 0, now, now); // 40 + 16
        assertThat(r.score()).isEqualTo(56);
        assertThat(r.priority()).isEqualTo(Priority.HIGH);
    }

    @Test
    void clusterAndAgeEscalateToCritical() {
        var r = svc.calculate(4, ImpactLevel.STREET, 2, now.minus(Duration.ofDays(7)), now); // 40+16+10+10
        assertThat(r.score()).isEqualTo(76);
        assertThat(r.priority()).isEqualTo(Priority.CRITICAL);
        assertThat(r.reason()).contains("age 10");
    }

    @Test
    void componentsAreCapped() {
        var r = svc.calculate(9, ImpactLevel.CITY_WIDE, 50, now.minus(Duration.ofDays(400)), now);
        assertThat(r.score()).isEqualTo(50 + 32 + 20 + 20);
    }

    @Test
    void thresholds() {
        assertThat(PriorityService.toPriority(29)).isEqualTo(Priority.LOW);
        assertThat(PriorityService.toPriority(30)).isEqualTo(Priority.MEDIUM);
        assertThat(PriorityService.toPriority(50)).isEqualTo(Priority.HIGH);
        assertThat(PriorityService.toPriority(70)).isEqualTo(Priority.CRITICAL);
    }

    @Test
    void supportersAndOverdueAddPoints() {
        var r = svc.calculate(4, ImpactLevel.STREET, 0, 3, true, now, now); // 40+16+15+15
        assertThat(r.score()).isEqualTo(86);
        assertThat(r.priority()).isEqualTo(Priority.CRITICAL);
        assertThat(r.reason()).contains("supporters 15").contains("overdue 15");
        assertThat(svc.calculate(4, ImpactLevel.STREET, 0, 10, false, now, now).score()).isEqualTo(76); // capped at 20
    }
}
