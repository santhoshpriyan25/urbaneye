package com.civicpulse.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class DashboardDtos {
    private DashboardDtos() {}

    public record CitizenDashboard(long total, long pending, long resolved, long reopened,
                                   Map<String, Long> byStatus, List<ComplaintDtos.ComplaintSummary> recent,
                                   List<ComplaintDtos.ComplaintSummary> supported) {}

    public record AdminDashboard(long total, long pending, long resolved, long highPriority,
                                 long critical, long unassigned, long overdue, long autoClosed,
                                 double avgResolutionHours, Double verifiedRate, Double slaCompliance,
                                 Map<String, Long> byStatus, Map<String, Long> byCategory,
                                 Map<String, Long> byPriority, Map<String, Long> byDepartment,
                                 List<TrendPoint> last14Days,
                                 List<ComplaintDtos.ComplaintSummary> recent,
                                 List<MapPoint> mapPoints) {}

    public record TrendPoint(String date, long reported, long resolved) {}

    public record MapPoint(Long id, String complaintCode, String title, double latitude, double longitude,
                           String status, String priority, String categoryName, boolean overdue) {}

    /** Department accountability scorecard. Null values mean "not enough data yet". */
    public record DepartmentScore(Long id, String name, long assigned, long open, long resolved, long overdueOpen,
                                  Double slaCompliance, Double avgResolutionHours, Double reopenRate,
                                  Double avgRating, Double verifiedRate, Integer score, String grade) {}

    /** Public, anonymous view: no names, emails or photos. */
    public record PublicPoint(String complaintCode, String title, String categoryName, String status, String priority,
                              double latitude, double longitude, Instant createdAt, int supportCount, boolean overdue) {}

    public record PublicDepartment(String name, Integer score, String grade, long resolved,
                                   Double slaCompliance, Double avgRating) {}

    public record PublicOverview(long total, long open, long resolved, long overdue,
                                 Double verifiedRate, Double slaCompliance, double avgResolutionHours,
                                 Map<String, Long> byCategory, List<PublicPoint> points,
                                 List<PublicDepartment> departments, Instant generatedAt) {}
}
