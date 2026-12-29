package com.civicpulse.service;

import com.civicpulse.dto.DashboardDtos.*;
import com.civicpulse.entity.*;
import com.civicpulse.repository.ComplaintRepository;
import com.civicpulse.repository.ComplaintSupportRepository;
import com.civicpulse.repository.DepartmentRepository;
import com.civicpulse.repository.IssueCategoryRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardService {
    private final ComplaintRepository complaints;
    private final IssueCategoryRepository categories;
    private final DepartmentRepository departments;
    private final ComplaintSupportRepository supports;

    public DashboardService(ComplaintRepository complaints, IssueCategoryRepository categories,
                            DepartmentRepository departments, ComplaintSupportRepository supports) {
        this.complaints = complaints;
        this.categories = categories;
        this.departments = departments;
        this.supports = supports;
    }

    @Transactional(readOnly = true)
    public CitizenDashboard citizen(Long userId) {
        List<Complaint> list = complaints.findByReporterIdOrderByCreatedAtDesc(userId);
        long resolved = list.stream().filter(c -> c.getStatus() == ComplaintStatus.RESOLVED).count();
        long reopened = list.stream().filter(c -> c.getStatus() == ComplaintStatus.REOPENED).count();
        var supported = supports.findByUserIdOrderByCreatedAtDesc(userId).stream().limit(5)
                .map(s -> ComplaintMapper.summary(s.getComplaint(), true)).toList();
        return new CitizenDashboard(list.size(), list.size() - resolved, resolved, reopened, byStatus(list),
                list.stream().limit(5).map(ComplaintMapper::summary).toList(), supported);
    }

    @Transactional(readOnly = true)
    public AdminDashboard admin() {
        Instant now = Instant.now();
        List<Complaint> all = complaints.findAllByOrderByCreatedAtDesc();
        long resolved = all.stream().filter(c -> c.getStatus() == ComplaintStatus.RESOLVED).count();
        long high = all.stream().filter(c -> c.getStatus().isOpen()
                && (c.getPriority() == Priority.HIGH || c.getPriority() == Priority.CRITICAL)).count();
        long critical = all.stream().filter(c -> c.getStatus().isOpen() && c.getPriority() == Priority.CRITICAL).count();
        long unassigned = all.stream().filter(c -> c.getStatus().isOpen() && c.getDepartment() == null).count();
        long overdue = all.stream().filter(c -> c.isOverdue(now)).count();
        long autoClosed = all.stream().filter(Complaint::isAutoClosed).count();

        Map<String, Long> byCategory = new LinkedHashMap<>();
        categories.findAll(Sort.by("id")).forEach(cat -> byCategory.put(cat.getName(), 0L));
        all.forEach(c -> byCategory.merge(c.getCategory().getName(), 1L, Long::sum));

        Map<String, Long> byPriority = new LinkedHashMap<>();
        for (Priority p : Priority.values()) byPriority.put(p.name(), 0L);
        all.stream().filter(c -> c.getStatus().isOpen()).forEach(c -> byPriority.merge(c.getPriority().name(), 1L, Long::sum));

        Map<String, Long> byDept = all.stream().filter(c -> c.getDepartment() != null)
                .collect(Collectors.groupingBy(c -> c.getDepartment().getName(), TreeMap::new, Collectors.counting()));

        List<MapPoint> points = all.stream().limit(500).map(c -> new MapPoint(c.getId(), c.getComplaintCode(), c.getTitle(),
                c.getLatitude(), c.getLongitude(), c.getStatus().name(), c.getPriority().name(),
                c.getCategory().getName(), c.isOverdue(now))).toList();

        return new AdminDashboard(all.size(), all.size() - resolved, resolved, high, critical, unassigned, overdue, autoClosed,
                avgResolutionHours(all), verifiedRate(all), slaCompliance(all), byStatus(all), byCategory, byPriority, byDept,
                trend(all), all.stream().limit(8).map(ComplaintMapper::summary).toList(), points);
    }

    /** Department accountability scorecard, best first. */
    @Transactional(readOnly = true)
    public List<DepartmentScore> scorecard() {
        Instant now = Instant.now();
        Map<Long, List<Complaint>> byDept = complaints.findAll().stream().filter(c -> c.getDepartment() != null)
                .collect(Collectors.groupingBy(c -> c.getDepartment().getId()));
        List<DepartmentScore> out = new ArrayList<>();
        for (Department d : departments.findAll(Sort.by("name"))) {
            List<Complaint> list = byDept.getOrDefault(d.getId(), List.of());
            long open = list.stream().filter(c -> c.getStatus().isOpen()).count();
            long resolved = list.size() - open;
            long overdueOpen = list.stream().filter(c -> c.isOverdue(now)).count();
            Double sla = slaCompliance(list);
            Double verified = verifiedRate(list);
            Double reopen = reopenRate(list);
            Double rating = avgRating(list);
            Double avgH = resolved == 0 ? null : avgResolutionHours(list);
            Integer score = score(sla, verified, reopen, rating);
            out.add(new DepartmentScore(d.getId(), d.getName(), list.size(), open, resolved, overdueOpen,
                    sla, avgH, reopen, rating, verified, score, grade(score)));
        }
        out.sort(Comparator.comparing((DepartmentScore s) -> s.score() == null ? -1 : s.score()).reversed()
                .thenComparing(DepartmentScore::name));
        return out;
    }

    /** Anonymous city-wide view for the public transparency page. */
    @Transactional(readOnly = true)
    public PublicOverview publicOverview() {
        Instant now = Instant.now();
        List<Complaint> all = complaints.findAllByOrderByCreatedAtDesc().stream()
                .filter(c -> c.getDuplicateOf() == null).toList();
        long resolved = all.stream().filter(c -> c.getStatus() == ComplaintStatus.RESOLVED).count();
        Map<String, Long> byCategory = new LinkedHashMap<>();
        categories.findAll(Sort.by("id")).forEach(cat -> byCategory.put(cat.getName(), 0L));
        all.forEach(c -> byCategory.merge(c.getCategory().getName(), 1L, Long::sum));
        List<PublicPoint> points = all.stream().limit(1000).map(c -> new PublicPoint(c.getComplaintCode(), c.getTitle(),
                c.getCategory().getName(), c.getStatus().name(), c.getPriority().name(), c.getLatitude(), c.getLongitude(),
                c.getCreatedAt(), c.getSupportCount(), c.isOverdue(now))).toList();
        List<PublicDepartment> depts = scorecard().stream().filter(s -> s.assigned() > 0)
                .map(s -> new PublicDepartment(s.name(), s.score(), s.grade(), s.resolved(), s.slaCompliance(), s.avgRating()))
                .toList();
        return new PublicOverview(all.size(), all.size() - resolved, resolved, all.stream().filter(c -> c.isOverdue(now)).count(),
                verifiedRate(all), slaCompliance(all), avgResolutionHours(all), byCategory, points, depts, now);
    }

    // ------------------------------------------------------------------ metrics (package-private for tests)

    /** % of currently resolved complaints that the citizen confirmed. */
    static Double verifiedRate(List<Complaint> list) {
        List<Complaint> res = list.stream().filter(c -> c.getStatus() == ComplaintStatus.RESOLVED).toList();
        if (res.isEmpty()) return null;
        return pct(res.stream().filter(c -> Boolean.TRUE.equals(c.getCitizenVerified())).count(), res.size());
    }

    /** % of currently resolved complaints resolved within their deadline. */
    static Double slaCompliance(List<Complaint> list) {
        List<Complaint> res = list.stream().filter(c -> c.getStatus() == ComplaintStatus.RESOLVED).toList();
        if (res.isEmpty()) return null;
        return pct(res.stream().filter(c -> !c.isSlaBreached()).count(), res.size());
    }

    /** % of complaints that were resolved at least once and then reopened by the citizen. */
    static Double reopenRate(List<Complaint> list) {
        List<Complaint> everResolved = list.stream().filter(c -> c.getUpdates().stream()
                .anyMatch(u -> u.getToStatus() == ComplaintStatus.RESOLVED && u.getFromStatus() != ComplaintStatus.RESOLVED)).toList();
        if (everResolved.isEmpty()) return null;
        long reopened = everResolved.stream().filter(c -> c.getFeedback().stream().anyMatch(f -> !f.isConfirmed())).count();
        return pct(reopened, everResolved.size());
    }

    static Double avgRating(List<Complaint> list) {
        OptionalDouble avg = list.stream().flatMap(c -> c.getFeedback().stream())
                .filter(f -> f.isConfirmed() && f.getRating() != null).mapToInt(ComplaintFeedback::getRating).average();
        return avg.isPresent() ? Math.round(avg.getAsDouble() * 10) / 10.0 : null;
    }

    static double avgResolutionHours(List<Complaint> list) {
        double h = list.stream().filter(c -> c.getResolvedAt() != null)
                .mapToLong(c -> Duration.between(c.getCreatedAt(), c.getResolvedAt()).toMinutes())
                .average().orElse(0) / 60.0;
        return Math.round(h * 10) / 10.0;
    }

    /**
     * Score 0-100 = weighted average of the components that have data:
     * SLA compliance 40%, citizen-verified rate 25%, (100 - reopen rate) 20%, rating/5 15%.
     */
    static Integer score(Double sla, Double verified, Double reopen, Double rating) {
        double sum = 0, weight = 0;
        if (sla != null) { sum += sla * 40; weight += 40; }
        if (verified != null) { sum += verified * 25; weight += 25; }
        if (reopen != null) { sum += (100 - reopen) * 20; weight += 20; }
        if (rating != null) { sum += (rating / 5.0 * 100) * 15; weight += 15; }
        if (weight == 0) return null;
        return (int) Math.round(sum / weight);
    }

    static String grade(Integer score) {
        if (score == null) return "N/A";
        if (score >= 85) return "A";
        if (score >= 70) return "B";
        if (score >= 55) return "C";
        if (score >= 40) return "D";
        return "E";
    }

    private static Double pct(long part, long total) {
        return Math.round(part * 1000.0 / total) / 10.0;
    }

    private static List<TrendPoint> trend(List<Complaint> all) {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);
        List<TrendPoint> trend = new ArrayList<>();
        for (int i = 13; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            long rep = all.stream().filter(c -> c.getCreatedAt().atZone(zone).toLocalDate().equals(d)).count();
            long res = all.stream().filter(c -> c.getResolvedAt() != null && c.getResolvedAt().atZone(zone).toLocalDate().equals(d)).count();
            trend.add(new TrendPoint(d.toString(), rep, res));
        }
        return trend;
    }

    private static Map<String, Long> byStatus(List<Complaint> list) {
        Map<String, Long> m = new LinkedHashMap<>();
        for (ComplaintStatus s : ComplaintStatus.values()) m.put(s.name(), 0L);
        list.forEach(c -> m.merge(c.getStatus().name(), 1L, Long::sum));
        return m;
    }
}
