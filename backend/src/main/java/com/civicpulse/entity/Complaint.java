package com.civicpulse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "complaints", indexes = {
        @Index(name = "idx_complaints_status", columnList = "status"),
        @Index(name = "idx_complaints_category", columnList = "category_id"),
        @Index(name = "idx_complaints_reporter", columnList = "reporter_id"),
        @Index(name = "idx_complaints_created", columnList = "created_at")
})
@Getter @Setter @NoArgsConstructor
public class Complaint {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "complaint_code", nullable = false, unique = true, length = 40)
    private String complaintCode;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private IssueCategory category;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reporter_id", nullable = false)
    private User reporter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ComplaintStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Priority priority;

    @Column(name = "priority_score", nullable = false)
    private int priorityScore;

    @Column(name = "priority_reason", length = 300)
    private String priorityReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "impact_level", nullable = false, length = 20)
    private ImpactLevel impactLevel;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(length = 255)
    private String address;

    /** null = not yet answered, true = citizen confirmed, false = citizen reopened. */
    @Column(name = "citizen_verified")
    private Boolean citizenVerified;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "duplicate_of_id")
    private Complaint duplicateOf;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    // ---- accountability add-ons ------------------------------------------

    /** Start of the current SLA clock (creation, or the last reopen). */
    @Column(name = "sla_start_at")
    private Instant slaStartAt;

    /** SLA deadline = slaStartAt + category SLA. */
    @Column(name = "due_at")
    private Instant dueAt;

    /** Sticky flag: the deadline was missed at least once. */
    @Column(name = "sla_breached", columnDefinition = "boolean default false")
    private boolean slaBreached;

    /** Resolved but the reporter never verified within the window. */
    @Column(name = "auto_closed", columnDefinition = "boolean default false")
    private boolean autoClosed;

    /** Number of "me too" supporters (denormalised from complaint_supporters). */
    @Column(name = "support_count", columnDefinition = "integer default 0")
    private int supportCount;

    @OneToMany(mappedBy = "complaint", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("uploadedAt ASC")
    private List<ComplaintImage> images = new ArrayList<>();

    @OneToMany(mappedBy = "complaint", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt ASC")
    private List<ComplaintUpdate> updates = new ArrayList<>();

    @OneToMany(mappedBy = "complaint", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt ASC")
    private List<ComplaintFeedback> feedback = new ArrayList<>();

    public boolean isOverdue(Instant now) {
        return status != ComplaintStatus.RESOLVED && dueAt != null && now.isAfter(dueAt);
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void addImage(ComplaintImage image) {
        image.setComplaint(this);
        images.add(image);
    }

    public void addUpdate(ComplaintUpdate update) {
        update.setComplaint(this);
        updates.add(update);
    }

    public void addFeedback(ComplaintFeedback fb) {
        fb.setComplaint(this);
        feedback.add(fb);
    }
}
