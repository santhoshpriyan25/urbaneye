package com.civicpulse.service;

import com.civicpulse.entity.Complaint;
import com.civicpulse.entity.ComplaintStatus;
import com.civicpulse.entity.IssueCategory;
import com.civicpulse.repository.ComplaintRepository;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class DuplicateDetectionServiceTest {
    private final ComplaintRepository repo = mock(ComplaintRepository.class);
    private final DuplicateDetectionService svc = new DuplicateDetectionService(repo, 150, 7);
    private final Instant t = Instant.parse("2026-12-20T10:00:00Z");

    private Complaint c(long id, double lat, double lon, Instant at) {
        IssueCategory cat = new IssueCategory();
        cat.setId(1L);
        Complaint c = new Complaint();
        c.setId(id);
        c.setComplaintCode("CP-" + id);
        c.setTitle("Pothole " + id);
        c.setCategory(cat);
        c.setLatitude(lat);
        c.setLongitude(lon);
        c.setCreatedAt(at);
        c.setStatus(ComplaintStatus.SUBMITTED);
        return c;
    }

    @Test
    void findsNearbyAndIgnoresFarAndSelf() {
        Complaint base = c(1, 13.0827, 80.2707, t);
        Complaint near = c(2, 13.0830, 80.2709, t.plus(Duration.ofHours(5)));   // ~40 m
        Complaint far = c(3, 13.0900, 80.2800, t.plus(Duration.ofHours(1)));    // ~1.3 km
        when(repo.findByCategoryIdAndCreatedAtBetween(eq(1L), any(), any())).thenReturn(List.of(base, near, far));

        var result = svc.findCandidates(base);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(2L);
        assertThat(result.get(0).distanceMeters()).isLessThan(150);
        assertThat(result.get(0).hoursApart()).isEqualTo(5);
        verify(repo).findByCategoryIdAndCreatedAtBetween(eq(1L), eq(t.minus(Duration.ofDays(7))), eq(t.plus(Duration.ofDays(7))));
    }

    @Test
    void haversineIsAccurate() {
        // Chennai Central -> Egmore is roughly 1.7 km
        double d = GeoUtils.distanceMeters(13.0827, 80.2752, 13.0784, 80.2604);
        assertThat(d).isBetween(1500.0, 1800.0);
    }
}
