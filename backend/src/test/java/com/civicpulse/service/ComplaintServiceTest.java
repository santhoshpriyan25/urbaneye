package com.civicpulse.service;

import com.civicpulse.dto.ComplaintDtos.*;
import com.civicpulse.entity.*;
import com.civicpulse.exception.BadRequestException;
import com.civicpulse.exception.ForbiddenException;
import com.civicpulse.repository.*;
import com.civicpulse.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ComplaintServiceTest {
    ComplaintRepository complaints = mock(ComplaintRepository.class);
    IssueCategoryRepository categories = mock(IssueCategoryRepository.class);
    DepartmentRepository departments = mock(DepartmentRepository.class);
    UserRepository users = mock(UserRepository.class);
    ComplaintSupportRepository supports = mock(ComplaintSupportRepository.class);
    DuplicateDetectionService dup = mock(DuplicateDetectionService.class);
    FileStorageService storage = mock(FileStorageService.class);
    ComplaintService svc;
    static final MockMultipartFile PNG = new MockMultipartFile("images", "fix.png", "image/png",
            new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0});

    User citizen, admin, other;
    IssueCategory road;

    @BeforeEach
    void setup() {
        svc = new ComplaintService(complaints, categories, departments, users, supports, new PriorityService(), dup, storage, 5, true, 10080);
        citizen = user(1L, Role.CITIZEN);
        admin = user(2L, Role.ADMIN);
        other = user(3L, Role.CITIZEN);
        road = new IssueCategory();
        road.setId(10L);
        road.setName("Road Damage");
        road.setCode("ROAD_DAMAGE");
        road.setSeverityWeight(4);
        road.setSlaMinutes(72 * 60);
        when(users.findById(1L)).thenReturn(Optional.of(citizen));
        when(users.findById(2L)).thenReturn(Optional.of(admin));
        when(users.findById(3L)).thenReturn(Optional.of(other));
        when(categories.findById(10L)).thenReturn(Optional.of(road));
        when(complaints.saveAndFlush(any())).thenAnswer(i -> { Complaint c = i.getArgument(0); if (c.getId() == null) c.setId(42L); return c; });
        when(complaints.save(any())).thenAnswer(i -> i.getArgument(0));
        when(storage.store(any(), anyString())).thenReturn(new FileStorageService.StoredFile("f.png", "/uploads/f.png", "image/png", 12));
    }

    private static User user(Long id, Role r) {
        User u = new User();
        u.setId(id);
        u.setFullName("U" + id);
        u.setEmail("u" + id + "@x.com");
        u.setRole(r);
        return u;
    }

    private static UserPrincipal p(User u) {
        return new UserPrincipal(u.getId(), u.getEmail(), u.getRole());
    }

    private Complaint existing(ComplaintStatus s) {
        Complaint c = new Complaint();
        c.setId(5L);
        c.setComplaintCode("CP-2026-000005");
        c.setTitle("Pothole");
        c.setDescription("Big pothole");
        c.setCategory(road);
        c.setReporter(citizen);
        c.setStatus(s);
        c.setPriority(Priority.HIGH);
        c.setImpactLevel(ImpactLevel.STREET);
        c.setCreatedAt(Instant.now());
        SlaService.startClock(c, c.getCreatedAt());
        when(complaints.findById(5L)).thenReturn(Optional.of(c));
        return c;
    }

    @Test
    void createGeneratesCodePriorityAndHistory() {
        var d = svc.create(new CreateComplaintRequest("Huge pothole", "Pothole near the bus stop", 10L,
                ImpactLevel.STREET, 13.08, 80.27, "Anna Salai"), null, p(citizen));
        assertThat(d.complaintCode()).matches("CP-\\d{4}-000042");
        assertThat(d.status()).isEqualTo(ComplaintStatus.SUBMITTED);
        assertThat(d.priority()).isEqualTo(Priority.HIGH);
        assertThat(d.history()).hasSize(1);
    }

    @Test
    void createRejectsUnknownCategory() {
        assertThatThrownBy(() -> svc.create(new CreateComplaintRequest("Huge pothole", "Pothole near stop", 99L,
                null, 13.0, 80.0, null), null, p(citizen))).isInstanceOf(BadRequestException.class);
    }

    @Test
    void fullLifecycleWithConfirm() {
        Complaint c = existing(ComplaintStatus.SUBMITTED);
        Department d = new Department("Roads", null, null);
        d.setId(1L);
        when(departments.findById(1L)).thenReturn(Optional.of(d));

        svc.updateStatus(5L, new StatusUpdateRequest(ComplaintStatus.UNDER_REVIEW, "Looking"), p(admin));
        svc.assign(5L, new AssignRequest(1L, null), p(admin));
        svc.updateStatus(5L, new StatusUpdateRequest(ComplaintStatus.IN_PROGRESS, null), p(admin));
        svc.resolve(5L, "Filled", List.of(PNG), p(admin));
        assertThat(c.getStatus()).isEqualTo(ComplaintStatus.RESOLVED);
        assertThat(c.getResolvedAt()).isNotNull();

        svc.confirm(5L, new ConfirmRequest(5, "Thanks"), p(citizen));
        assertThat(c.getCitizenVerified()).isTrue();
        assertThat(c.getFeedback()).hasSize(1);
        assertThat(c.getUpdates()).hasSize(5);
    }

    @Test
    void reopenByCitizen() {
        Complaint c = existing(ComplaintStatus.RESOLVED);
        svc.reopen(5L, new ReopenRequest("Still broken"), p(citizen));
        assertThat(c.getStatus()).isEqualTo(ComplaintStatus.REOPENED);
        assertThat(c.getCitizenVerified()).isFalse();
    }

    @Test
    void invalidTransitionsRejected() {
        existing(ComplaintStatus.SUBMITTED);
        assertThatThrownBy(() -> svc.updateStatus(5L, new StatusUpdateRequest(ComplaintStatus.IN_PROGRESS, null), p(admin)))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> svc.resolve(5L, null, null, p(admin))).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> svc.updateStatus(5L, new StatusUpdateRequest(ComplaintStatus.ASSIGNED, null), p(admin)))
                .hasMessageContaining("department");
    }

    @Test
    void citizensCannotSeeOrVerifyOthersComplaints() {
        existing(ComplaintStatus.RESOLVED);
        assertThatThrownBy(() -> svc.get(5L, p(other))).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> svc.confirm(5L, null, p(other))).isInstanceOf(ForbiddenException.class);
        assertThat(svc.get(5L, p(admin)).reporterEmail()).isEqualTo("u1@x.com");
    }

    @Test
    void cannotConfirmUnresolved() {
        existing(ComplaintStatus.IN_PROGRESS);
        assertThatThrownBy(() -> svc.confirm(5L, null, p(citizen))).isInstanceOf(BadRequestException.class);
    }

    @Test
    void createSetsSlaDeadlineFromCategory() {
        var d = svc.create(new CreateComplaintRequest("Huge pothole", "Pothole near the bus stop", 10L,
                ImpactLevel.STREET, 13.08, 80.27, null), null, p(citizen));
        assertThat(d.dueAt()).isNotNull();
        assertThat(Duration.between(d.createdAt(), d.dueAt()).toHours()).isEqualTo(72);
        assertThat(d.overdue()).isFalse();
    }

    @Test
    void resolveWithoutPhotoIsRejected() {
        existing(ComplaintStatus.IN_PROGRESS);
        assertThatThrownBy(() -> svc.resolve(5L, "Done", null, p(admin)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("resolution photo");
    }

    @Test
    void overdueComplaintIsFlaggedAndEscalated() {
        Complaint c = existing(ComplaintStatus.ASSIGNED);
        c.setCreatedAt(Instant.now().minus(Duration.ofDays(4)));
        SlaService.startClock(c, c.getCreatedAt()); // 72 h SLA -> already overdue
        when(complaints.findByDueAtIsNull()).thenReturn(List.of());
        when(complaints.findByStatusNot(ComplaintStatus.RESOLVED)).thenReturn(List.of(c));
        when(complaints.findByStatusAndCitizenVerifiedIsNullAndAutoClosedFalseAndResolvedAtBefore(any(), any())).thenReturn(List.of());
        when(users.findByEmailIgnoreCase(anyString())).thenReturn(Optional.of(admin));

        var r = svc.runMaintenance();
        assertThat(r.newlyOverdue()).isEqualTo(1);
        assertThat(c.isSlaBreached()).isTrue();
        assertThat(c.getPriorityReason()).contains("overdue 15");
        // running again does not add a second "missed" entry
        assertThat(svc.runMaintenance().newlyOverdue()).isZero();
    }

    @Test
    void unverifiedResolutionIsAutoClosed() {
        Complaint c = existing(ComplaintStatus.RESOLVED);
        c.setResolvedAt(Instant.now().minus(Duration.ofDays(8)));
        when(complaints.findByDueAtIsNull()).thenReturn(List.of());
        when(complaints.findByStatusNot(ComplaintStatus.RESOLVED)).thenReturn(List.of());
        when(complaints.findByStatusAndCitizenVerifiedIsNullAndAutoClosedFalseAndResolvedAtBefore(any(), any())).thenReturn(List.of(c));
        when(users.findByEmailIgnoreCase(anyString())).thenReturn(Optional.of(admin));

        assertThat(svc.runMaintenance().autoClosed()).isEqualTo(1);
        assertThat(c.isAutoClosed()).isTrue();
        // citizen can still confirm later
        svc.confirm(5L, new ConfirmRequest(4, null), p(citizen));
        assertThat(c.isAutoClosed()).isFalse();
        assertThat(c.getCitizenVerified()).isTrue();
    }

    @Test
    void meTooSupportRaisesPriorityAndBlocksMisuse() {
        Complaint c = existing(ComplaintStatus.SUBMITTED);
        when(supports.existsByComplaintIdAndUserId(5L, 3L)).thenReturn(false);
        var d = svc.support(5L, p(other));
        assertThat(d.supportCount()).isEqualTo(1);
        assertThat(d.reporterName()).isEqualTo("Citizen"); // supporter does not see the reporter's name
        assertThat(c.getPriorityReason()).contains("supporters 5");

        assertThatThrownBy(() -> svc.support(5L, p(citizen))).isInstanceOf(BadRequestException.class); // own complaint
        assertThatThrownBy(() -> svc.support(5L, p(admin))).isInstanceOf(ForbiddenException.class);
        when(supports.existsByComplaintIdAndUserId(5L, 3L)).thenReturn(true);
        assertThatThrownBy(() -> svc.support(5L, p(other))).isInstanceOf(com.civicpulse.exception.ConflictException.class);
    }

    @Test
    void reopenRestartsSlaClock() {
        Complaint c = existing(ComplaintStatus.RESOLVED);
        c.setDueAt(Instant.now().minus(Duration.ofDays(1)));
        svc.reopen(5L, new ReopenRequest("Still broken"), p(citizen));
        assertThat(c.getDueAt()).isAfter(Instant.now().plus(Duration.ofHours(71)));
    }
}
