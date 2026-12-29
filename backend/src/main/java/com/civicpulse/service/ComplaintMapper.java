package com.civicpulse.service;

import com.civicpulse.dto.ComplaintDtos.*;
import com.civicpulse.entity.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class ComplaintMapper {
    private ComplaintMapper() {}

    public static ComplaintSummary summary(Complaint c) {
        return summary(c, false);
    }

    public static ComplaintSummary summary(Complaint c, boolean hideReporter) {
        Instant now = Instant.now();
        String thumb = c.getImages().stream().filter(i -> i.getImageType() == ImageType.ISSUE)
                .map(ComplaintImage::getUrl).findFirst().orElse(null);
        return new ComplaintSummary(c.getId(), c.getComplaintCode(), c.getTitle(),
                c.getCategory().getName(), c.getCategory().getCode(), c.getStatus(), c.getPriority(),
                c.getPriorityScore(), c.getLatitude(), c.getLongitude(), c.getAddress(),
                c.getDepartment() == null ? null : c.getDepartment().getName(),
                hideReporter ? "Citizen" : c.getReporter().getFullName(), thumb, c.getCreatedAt(), c.getUpdatedAt(),
                c.getDueAt(), c.isOverdue(now), c.getSupportCount(), c.isAutoClosed());
    }

    public static ComplaintDetail detail(Complaint c, boolean forAdmin) {
        return detail(c, forAdmin, false, false);
    }

    /**
     * @param supportedByMe whether the viewer has pressed "me too"
     * @param hideReporter  true when the viewer is only a supporter (privacy)
     */
    public static ComplaintDetail detail(Complaint c, boolean forAdmin, boolean supportedByMe, boolean hideReporter) {
        Instant now = Instant.now();
        List<ImageResponse> images = c.getImages().stream().map(i -> new ImageResponse(i.getId(), i.getUrl(),
                i.getImageType().name(), i.getContentType(), i.getSizeBytes(), i.getUploadedAt())).toList();
        List<UpdateResponse> history = c.getUpdates().stream().map(u -> new UpdateResponse(u.getId(),
                u.getFromStatus(), u.getToStatus(), u.getRemark(),
                hideReporter && u.getUpdatedBy().getRole() == Role.CITIZEN ? "Citizen" : u.getUpdatedBy().getFullName(),
                u.getUpdatedBy().getRole().name(), u.getCreatedAt())).toList();
        List<FeedbackResponse> fb = c.getFeedback().stream().map(f -> new FeedbackResponse(f.getId(),
                f.isConfirmed(), f.getRating(), f.getComment(),
                hideReporter ? "Citizen" : f.getUser().getFullName(), f.getCreatedAt())).toList();
        List<ComplaintStatus> next = forAdmin
                ? new ArrayList<>(c.getStatus().allowedNext().stream().filter(s -> s != ComplaintStatus.REOPENED).toList())
                : List.of();
        return new ComplaintDetail(c.getId(), c.getComplaintCode(), c.getTitle(), c.getDescription(),
                c.getCategory().getId(), c.getCategory().getName(), c.getCategory().getCode(),
                c.getStatus(), next, c.getPriority(), c.getPriorityScore(), c.getPriorityReason(), c.getImpactLevel(),
                c.getLatitude(), c.getLongitude(), c.getAddress(),
                c.getDepartment() == null ? null : c.getDepartment().getId(),
                c.getDepartment() == null ? null : c.getDepartment().getName(),
                c.getReporter().getId(), hideReporter ? "Citizen" : c.getReporter().getFullName(),
                forAdmin ? c.getReporter().getEmail() : null,
                c.getCitizenVerified(), c.getDuplicateOf() == null ? null : c.getDuplicateOf().getComplaintCode(),
                c.getCreatedAt(), c.getUpdatedAt(), c.getResolvedAt(),
                c.getDueAt(), c.isOverdue(now), c.isSlaBreached(), SlaService.hours(c.getCategory().getSlaMinutes()),
                c.isAutoClosed(), c.getSupportCount(), supportedByMe,
                images, history, fb);
    }
}
