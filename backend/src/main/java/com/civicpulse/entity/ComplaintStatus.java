package com.civicpulse.entity;

import java.util.EnumSet;
import java.util.Set;

/**
 * Complaint lifecycle: SUBMITTED -> UNDER_REVIEW -> ASSIGNED -> IN_PROGRESS -> RESOLVED -> (REOPENED).
 */
public enum ComplaintStatus {
    SUBMITTED, UNDER_REVIEW, ASSIGNED, IN_PROGRESS, RESOLVED, REOPENED;

    public Set<ComplaintStatus> allowedNext() {
        return switch (this) {
            case SUBMITTED -> EnumSet.of(UNDER_REVIEW, ASSIGNED);
            case UNDER_REVIEW -> EnumSet.of(ASSIGNED);
            case ASSIGNED -> EnumSet.of(IN_PROGRESS);
            case IN_PROGRESS -> EnumSet.of(RESOLVED);
            case RESOLVED -> EnumSet.of(REOPENED);
            case REOPENED -> EnumSet.of(UNDER_REVIEW, ASSIGNED, IN_PROGRESS);
        };
    }

    public boolean canTransitionTo(ComplaintStatus target) {
        return target != null && allowedNext().contains(target);
    }

    public boolean isOpen() {
        return this != RESOLVED;
    }
}
