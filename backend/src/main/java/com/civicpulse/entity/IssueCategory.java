package com.civicpulse.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "issue_categories")
@Getter @Setter @NoArgsConstructor
public class IssueCategory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, unique = true, length = 80)
    private String name;

    /** 1 (minor) .. 5 (dangerous). Used by the priority rules. */
    @Column(name = "severity_weight", nullable = false)
    private int severityWeight;

    @Column(length = 300)
    private String description;

    /** Service-level target: minutes allowed from report to resolution. */
    @Column(name = "sla_minutes", columnDefinition = "integer default 4320")
    private int slaMinutes = 4320;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "default_department_id")
    private Department defaultDepartment;
}
