package com.civicpulse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** One row per status change / significant action: the complaint history. */
@Entity
@Table(name = "complaint_updates")
@Getter @Setter @NoArgsConstructor
public class ComplaintUpdate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "complaint_id", nullable = false)
    private Complaint complaint;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 20)
    private ComplaintStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 20)
    private ComplaintStatus toStatus;

    @Column(length = 500)
    private String remark;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "updated_by", nullable = false)
    private User updatedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }

    public static ComplaintUpdate of(ComplaintStatus from, ComplaintStatus to, String remark, User by) {
        ComplaintUpdate u = new ComplaintUpdate();
        u.setFromStatus(from);
        u.setToStatus(to);
        u.setRemark(remark);
        u.setUpdatedBy(by);
        u.setCreatedAt(Instant.now());
        return u;
    }
}
