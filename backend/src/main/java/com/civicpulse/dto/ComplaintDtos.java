package com.civicpulse.dto;

import com.civicpulse.entity.ComplaintStatus;
import com.civicpulse.entity.ImpactLevel;
import com.civicpulse.entity.Priority;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;

public final class ComplaintDtos {
    private ComplaintDtos() {}

    public record CreateComplaintRequest(
            @NotBlank(message = "Title is required") @Size(min = 5, max = 150, message = "Title must be 5-150 characters") String title,
            @NotBlank(message = "Description is required") @Size(min = 10, max = 2000, message = "Description must be 10-2000 characters") String description,
            @NotNull(message = "Category is required") Long categoryId,
            ImpactLevel impactLevel,
            @NotNull(message = "Latitude is required") @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
            @NotNull(message = "Longitude is required") @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
            @Size(max = 255) String address) {}

    public record StatusUpdateRequest(
            @NotNull(message = "Status is required") ComplaintStatus status,
            @Size(max = 500) String remark) {}

    public record AssignRequest(
            @NotNull(message = "Department is required") Long departmentId,
            @Size(max = 500) String remark) {}

    public record PriorityOverrideRequest(@NotNull Priority priority, @Size(max = 300) String reason) {}

    public record ConfirmRequest(@Min(1) @Max(5) Integer rating, @Size(max = 500) String comment) {}

    public record ReopenRequest(@NotBlank(message = "Please explain why the issue is not resolved") @Size(max = 500) String reason) {}

    public record MarkDuplicateRequest(@NotNull Long originalId) {}

    public record SlaUpdateRequest(
            @NotNull(message = "SLA hours are required")
            @DecimalMin(value = "0.05", message = "SLA must be at least 0.05 hours (3 minutes)")
            @DecimalMax(value = "8760", message = "SLA cannot exceed one year") Double slaHours) {}

    public record ImageResponse(Long id, String url, String imageType, String contentType, long sizeBytes, Instant uploadedAt) {}

    public record UpdateResponse(Long id, ComplaintStatus fromStatus, ComplaintStatus toStatus, String remark,
                                 String updatedBy, String updatedByRole, Instant createdAt) {}

    public record FeedbackResponse(Long id, boolean confirmed, Integer rating, String comment, String user, Instant createdAt) {}

    public record ComplaintSummary(Long id, String complaintCode, String title, String categoryName, String categoryCode,
                                   ComplaintStatus status, Priority priority, int priorityScore,
                                   double latitude, double longitude, String address, String departmentName,
                                   String reporterName, String thumbnailUrl, Instant createdAt, Instant updatedAt,
                                   Instant dueAt, boolean overdue, int supportCount, boolean autoClosed) {}

    public record ComplaintDetail(Long id, String complaintCode, String title, String description,
                                  Long categoryId, String categoryName, String categoryCode,
                                  ComplaintStatus status, List<ComplaintStatus> allowedNextStatuses,
                                  Priority priority, int priorityScore, String priorityReason, ImpactLevel impactLevel,
                                  double latitude, double longitude, String address,
                                  Long departmentId, String departmentName,
                                  Long reporterId, String reporterName, String reporterEmail,
                                  Boolean citizenVerified, String duplicateOfCode,
                                  Instant createdAt, Instant updatedAt, Instant resolvedAt,
                                  Instant dueAt, boolean overdue, boolean slaBreached, double slaHours,
                                  boolean autoClosed, int supportCount, boolean supportedByMe,
                                  List<ImageResponse> images, List<UpdateResponse> history,
                                  List<FeedbackResponse> feedback) {}

    public record DuplicateCandidate(Long id, String complaintCode, String title, ComplaintStatus status,
                                     double distanceMeters, long hoursApart, Instant createdAt) {}

    public record DuplicateGroup(ComplaintSummary complaint, List<DuplicateCandidate> candidates) {}

    public record NearbyComplaint(Long id, String complaintCode, String title, ComplaintStatus status,
                                  double distanceMeters, int supportCount, Instant createdAt,
                                  boolean mine, boolean supportedByMe) {}

    public record MaintenanceResult(int backfilled, int newlyOverdue, int autoClosed, int rescored, Instant ranAt) {}
}
