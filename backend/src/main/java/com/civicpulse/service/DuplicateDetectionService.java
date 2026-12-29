package com.civicpulse.service;

import com.civicpulse.dto.ComplaintDtos.DuplicateCandidate;
import com.civicpulse.entity.Complaint;
import com.civicpulse.entity.ComplaintStatus;
import com.civicpulse.repository.ComplaintRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Potential duplicates = same category AND within radius AND reported within +/- window days.
 * Results are only suggestions; an admin decides.
 */
@Service
public class DuplicateDetectionService {
    private final ComplaintRepository complaints;
    private final double radiusMeters;
    private final int windowDays;

    public DuplicateDetectionService(ComplaintRepository complaints,
                                     @Value("${app.duplicate.radius-meters}") double radiusMeters,
                                     @Value("${app.duplicate.window-days}") int windowDays) {
        this.complaints = complaints;
        this.radiusMeters = radiusMeters;
        this.windowDays = windowDays;
    }

    public List<DuplicateCandidate> findCandidates(Complaint c) {
        Instant from = c.getCreatedAt().minus(Duration.ofDays(windowDays));
        Instant to = c.getCreatedAt().plus(Duration.ofDays(windowDays));
        return filter(c, complaints.findByCategoryIdAndCreatedAtBetween(c.getCategory().getId(), from, to));
    }

    /** Pure function for unit testing. */
    public List<DuplicateCandidate> filter(Complaint c, List<Complaint> pool) {
        return pool.stream()
                .filter(o -> !Objects.equals(o.getId(), c.getId()))
                .map(o -> new Object[]{o, GeoUtils.distanceMeters(c.getLatitude(), c.getLongitude(), o.getLatitude(), o.getLongitude())})
                .filter(p -> (double) p[1] <= radiusMeters)
                .map(p -> {
                    Complaint o = (Complaint) p[0];
                    long hours = Math.abs(Duration.between(o.getCreatedAt(), c.getCreatedAt()).toHours());
                    return new DuplicateCandidate(o.getId(), o.getComplaintCode(), o.getTitle(), o.getStatus(),
                            Math.round((double) p[1] * 10) / 10.0, hours, o.getCreatedAt());
                })
                .sorted(Comparator.comparingDouble(DuplicateCandidate::distanceMeters))
                .toList();
    }

    /** Number of other open, nearby, same-category complaints in the recent window (public-impact signal). */
    public int countNearbyOpen(Long categoryId, double lat, double lon, Long excludeId) {
        Instant from = Instant.now().minus(Duration.ofDays(30));
        return (int) complaints.findByCategoryIdAndCreatedAtAfter(categoryId, from).stream()
                .filter(o -> !Objects.equals(o.getId(), excludeId))
                .filter(o -> o.getStatus().isOpen())
                .filter(o -> GeoUtils.distanceMeters(lat, lon, o.getLatitude(), o.getLongitude()) <= radiusMeters * 2)
                .count();
    }

    /** Open complaints near a point (optionally same category), nearest first. Used for "me too". */
    public List<Object[]> nearbyOpen(Long categoryId, double lat, double lon, double radius) {
        List<Complaint> pool = categoryId == null
                ? complaints.findByStatusNot(ComplaintStatus.RESOLVED)
                : complaints.findByCategoryIdAndStatusNot(categoryId, ComplaintStatus.RESOLVED);
        return pool.stream()
                .filter(o -> o.getDuplicateOf() == null)
                .map(o -> new Object[]{o, GeoUtils.distanceMeters(lat, lon, o.getLatitude(), o.getLongitude())})
                .filter(p -> (double) p[1] <= radius)
                .sorted(Comparator.comparingDouble(p -> (double) p[1]))
                .limit(5)
                .toList();
    }

    public double getRadiusMeters() { return radiusMeters; }
    public int getWindowDays() { return windowDays; }
}
