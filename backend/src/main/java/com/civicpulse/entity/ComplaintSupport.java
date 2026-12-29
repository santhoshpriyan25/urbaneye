package com.civicpulse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** A citizen saying "me too" on someone else's complaint instead of filing a duplicate. */
@Entity
@Table(name = "complaint_supporters", uniqueConstraints =
        @UniqueConstraint(name = "uk_support_complaint_user", columnNames = {"complaint_id", "user_id"}))
@Getter @Setter @NoArgsConstructor
public class ComplaintSupport {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "complaint_id", nullable = false)
    private Complaint complaint;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
