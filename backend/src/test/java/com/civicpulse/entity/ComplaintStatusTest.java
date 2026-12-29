package com.civicpulse.entity;

import org.junit.jupiter.api.Test;

import static com.civicpulse.entity.ComplaintStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

class ComplaintStatusTest {
    @Test
    void happyPathIsAllowed() {
        assertThat(SUBMITTED.canTransitionTo(UNDER_REVIEW)).isTrue();
        assertThat(UNDER_REVIEW.canTransitionTo(ASSIGNED)).isTrue();
        assertThat(ASSIGNED.canTransitionTo(IN_PROGRESS)).isTrue();
        assertThat(IN_PROGRESS.canTransitionTo(RESOLVED)).isTrue();
        assertThat(RESOLVED.canTransitionTo(REOPENED)).isTrue();
        assertThat(REOPENED.canTransitionTo(IN_PROGRESS)).isTrue();
    }

    @Test
    void skippingStepsIsRejected() {
        assertThat(SUBMITTED.canTransitionTo(RESOLVED)).isFalse();
        assertThat(SUBMITTED.canTransitionTo(IN_PROGRESS)).isFalse();
        assertThat(RESOLVED.canTransitionTo(IN_PROGRESS)).isFalse();
        assertThat(SUBMITTED.canTransitionTo(null)).isFalse();
    }
}
