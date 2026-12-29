package com.civicpulse.service;

import com.civicpulse.config.DataSeeder;
import com.civicpulse.dto.ComplaintDtos.*;
import com.civicpulse.dto.MetaDtos.CategoryResponse;
import com.civicpulse.entity.*;
import com.civicpulse.exception.BadRequestException;
import com.civicpulse.exception.ConflictException;
import com.civicpulse.exception.ForbiddenException;
import com.civicpulse.exception.NotFoundException;
import com.civicpulse.repository.*;
import com.civicpulse.security.UserPrincipal;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.Instant;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

@Service
public class ComplaintService {
    public static final String SLA_MISSED = "SLA deadline missed";
    public static final String AUTO_CLOSED = "Auto-closed as UNVERIFIED";

    private final ComplaintRepository complaints;
    private final IssueCategoryRepository categories;
    private final DepartmentRepository departments;
    private final UserRepository users;
    private final ComplaintSupportRepository supports;
    private final PriorityService priorityService;
    private final DuplicateDetectionService duplicates;
    private final FileStorageService storage;
    private final int maxFiles;
    private final boolean requireResolutionPhoto;
    private final long verifyWindowMinutes;

    public ComplaintService(ComplaintRepository complaints, IssueCategoryRepository categories,
                            DepartmentRepository departments, UserRepository users,
                            ComplaintSupportRepository supports,
                            PriorityService priorityService, DuplicateDetectionService duplicates,
                            FileStorageService storage,
                            @Value("${app.storage.max-files-per-complaint}") int maxFiles,
                            @Value("${app.verification.require-resolution-photo:true}") boolean requireResolutionPhoto,
                            @Value("${app.verification.window-minutes:10080}") long verifyWindowMinutes) {
        this.complaints = complaints;
        this.categories = categories;
        this.departments = departments;
        this.users = users;
        this.supports = supports;
        this.priorityService = priorityService;
        this.duplicates = duplicates;
        this.storage = storage;
        this.maxFiles = maxFiles;
        this.requireResolutionPhoto = requireResolutionPhoto;
        this.verifyWindowMinutes = verifyWindowMinutes;
    }

    // ------------------------------------------------------------------ citizen

    @Transactional
    public ComplaintDetail create(CreateComplaintRequest req, List<MultipartFile> files, UserPrincipal me) {
        List<MultipartFile> imgs = nonEmpty(files);
        if (imgs.size() > maxFiles) throw new BadRequestException("You can upload at most " + maxFiles + " images");
        imgs.forEach(storage::validate); // validate all before saving anything

        User reporter = user(me.id());
        IssueCategory cat = categories.findById(req.categoryId())
                .orElseThrow(() -> new BadRequestException("Unknown category"));

        Instant now = Instant.now();
        Complaint c = new Complaint();
        c.setTitle(req.title().trim());
        c.setDescription(req.description().trim());
        c.setCategory(cat);
        c.setReporter(reporter);
        c.setImpactLevel(req.impactLevel() == null ? ImpactLevel.STREET : req.impactLevel());
        c.setLatitude(req.latitude());
        c.setLongitude(req.longitude());
        c.setAddress(req.address() == null || req.address().isBlank() ? null : req.address().trim());
        c.setStatus(ComplaintStatus.SUBMITTED);
        c.setCreatedAt(now);
        c.setComplaintCode("TMP-" + System.nanoTime());
        SlaService.startClock(c, now);
        applyPriority(c, null);
        c.addUpdate(ComplaintUpdate.of(null, ComplaintStatus.SUBMITTED, "Complaint submitted", reporter));
        complaints.saveAndFlush(c);

        c.setComplaintCode(String.format("CP-%d-%06d", Year.now().getValue(), c.getId()));
        for (MultipartFile f : imgs) attach(c, f, ImageType.ISSUE);
        return ComplaintMapper.detail(complaints.saveAndFlush(c), false);
    }

    @Transactional(readOnly = true)
    public List<ComplaintSummary> mine(UserPrincipal me) {
        return complaints.findByReporterIdOrderByCreatedAtDesc(me.id()).stream().map(ComplaintMapper::summary).toList();
    }

    @Transactional(readOnly = true)
    public ComplaintDetail get(Long id, UserPrincipal me) {
        Complaint c = find(id);
        boolean owner = c.getReporter().getId().equals(me.id());
        boolean supporter = !owner && !me.isAdmin() && supports.existsByComplaintIdAndUserId(id, me.id());
        if (!me.isAdmin() && !owner && !supporter) {
            throw new ForbiddenException("You can only view complaints you reported or support");
        }
        return ComplaintMapper.detail(c, me.isAdmin(), supporter, supporter);
    }

    @Transactional(readOnly = true)
    public List<NearbyComplaint> nearby(Long categoryId, double lat, double lng, UserPrincipal me) {
        if (lat < -90 || lat > 90 || lng < -180 || lng > 180) throw new BadRequestException("Invalid coordinates");
        return duplicates.nearbyOpen(categoryId, lat, lng, duplicates.getRadiusMeters()).stream().map(p -> {
            Complaint o = (Complaint) p[0];
            boolean mine = o.getReporter().getId().equals(me.id());
            boolean supported = !mine && supports.existsByComplaintIdAndUserId(o.getId(), me.id());
            return new NearbyComplaint(o.getId(), o.getComplaintCode(), o.getTitle(), o.getStatus(),
                    Math.round((double) p[1] * 10) / 10.0, o.getSupportCount(), o.getCreatedAt(), mine, supported);
        }).toList();
    }

    /** "Me too": support an existing complaint instead of filing a duplicate. */
    @Transactional
    public ComplaintDetail support(Long id, UserPrincipal me) {
        if (me.isAdmin()) throw new ForbiddenException("Only citizens can support complaints");
        Complaint c = find(id);
        if (c.getReporter().getId().equals(me.id())) throw new BadRequestException("You reported this complaint yourself");
        if (c.getStatus() == ComplaintStatus.RESOLVED) throw new BadRequestException("This complaint is already resolved");
        if (c.getDuplicateOf() != null) {
            throw new BadRequestException("This complaint was merged into " + c.getDuplicateOf().getComplaintCode() + ". Support that one instead.");
        }
        if (supports.existsByComplaintIdAndUserId(id, me.id())) throw new ConflictException("You already support this complaint");
        ComplaintSupport s = new ComplaintSupport();
        s.setComplaint(c);
        s.setUser(user(me.id()));
        supports.save(s);
        c.setSupportCount(c.getSupportCount() + 1);
        if (!isManual(c)) applyPriority(c, c.getId());
        return ComplaintMapper.detail(complaints.saveAndFlush(c), false, true, true);
    }

    @Transactional
    public ComplaintDetail unsupport(Long id, UserPrincipal me) {
        Complaint c = find(id);
        ComplaintSupport s = supports.findByComplaintIdAndUserId(id, me.id())
                .orElseThrow(() -> new BadRequestException("You do not support this complaint"));
        supports.delete(s);
        c.setSupportCount(Math.max(0, c.getSupportCount() - 1));
        if (c.getStatus().isOpen() && !isManual(c)) applyPriority(c, c.getId());
        return ComplaintMapper.detail(complaints.saveAndFlush(c), false, false, true);
    }

    @Transactional(readOnly = true)
    public List<ComplaintSummary> supported(UserPrincipal me) {
        return supports.findByUserIdOrderByCreatedAtDesc(me.id()).stream()
                .map(s -> ComplaintMapper.summary(s.getComplaint(), true)).toList();
    }

    @Transactional
    public ComplaintDetail confirm(Long id, ConfirmRequest req, UserPrincipal me) {
        Complaint c = ownedResolved(id, me);
        User u = user(me.id());
        ComplaintFeedback fb = new ComplaintFeedback();
        fb.setUser(u);
        fb.setConfirmed(true);
        fb.setRating(req == null ? null : req.rating());
        fb.setComment(req == null ? null : req.comment());
        c.addFeedback(fb);
        c.setCitizenVerified(true);
        boolean wasAutoClosed = c.isAutoClosed();
        c.setAutoClosed(false);
        c.addUpdate(ComplaintUpdate.of(ComplaintStatus.RESOLVED, ComplaintStatus.RESOLVED,
                "Citizen confirmed the resolution" + (fb.getRating() != null ? " (rating " + fb.getRating() + "/5)" : "")
                        + (wasAutoClosed ? " after auto-close" : ""), u));
        return ComplaintMapper.detail(complaints.saveAndFlush(c), false);
    }

    @Transactional
    public ComplaintDetail reopen(Long id, ReopenRequest req, UserPrincipal me) {
        Complaint c = ownedResolved(id, me);
        User u = user(me.id());
        ComplaintFeedback fb = new ComplaintFeedback();
        fb.setUser(u);
        fb.setConfirmed(false);
        fb.setComment(req.reason().trim());
        c.addFeedback(fb);
        c.setCitizenVerified(false);
        c.setAutoClosed(false);
        c.setStatus(ComplaintStatus.REOPENED);
        c.setResolvedAt(null);
        SlaService.startClock(c, Instant.now()); // a reopened complaint gets a fresh deadline
        c.addUpdate(ComplaintUpdate.of(ComplaintStatus.RESOLVED, ComplaintStatus.REOPENED, req.reason().trim(), u));
        if (!isManual(c)) applyPriority(c, c.getId());
        return ComplaintMapper.detail(complaints.saveAndFlush(c), false);
    }

    @Transactional
    public ComplaintDetail addImages(Long id, List<MultipartFile> files, UserPrincipal me) {
        Complaint c = find(id);
        if (!c.getReporter().getId().equals(me.id())) throw new ForbiddenException("Only the reporter can add photos");
        long existing = c.getImages().stream().filter(i -> i.getImageType() == ImageType.ISSUE).count();
        List<MultipartFile> imgs = nonEmpty(files);
        if (imgs.isEmpty()) throw new BadRequestException("No files uploaded");
        if (existing + imgs.size() > maxFiles) throw new BadRequestException("A complaint can have at most " + maxFiles + " photos");
        imgs.forEach(storage::validate);
        for (MultipartFile f : imgs) attach(c, f, ImageType.ISSUE);
        return ComplaintMapper.detail(complaints.saveAndFlush(c), false);
    }

    // ------------------------------------------------------------------ admin

    @Transactional(readOnly = true)
    public Page<ComplaintSummary> search(ComplaintStatus status, Long categoryId, Priority priority, Long departmentId,
                                         String q, Boolean overdue, int page, int size, String sort) {
        Instant now = Instant.now();
        Specification<Complaint> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (status != null) p.add(cb.equal(root.get("status"), status));
            if (categoryId != null) p.add(cb.equal(root.get("category").get("id"), categoryId));
            if (priority != null) p.add(cb.equal(root.get("priority"), priority));
            if (departmentId != null) p.add(cb.equal(root.get("department").get("id"), departmentId));
            if (Boolean.TRUE.equals(overdue)) {
                p.add(cb.notEqual(root.get("status"), ComplaintStatus.RESOLVED));
                p.add(cb.lessThan(root.<Instant>get("dueAt"), now));
            }
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                p.add(cb.or(cb.like(cb.lower(root.<String>get("title")), like),
                        cb.like(cb.lower(root.<String>get("complaintCode")), like),
                        cb.like(cb.lower(root.<String>get("address")), like)));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        Sort s = switch (sort == null ? "" : sort) {
            case "oldest" -> Sort.by("createdAt").ascending();
            case "priority" -> Sort.by(Sort.Order.desc("priorityScore"), Sort.Order.desc("createdAt"));
            case "due" -> Sort.by(Sort.Order.asc("dueAt"), Sort.Order.desc("priorityScore"));
            case "support" -> Sort.by(Sort.Order.desc("supportCount"), Sort.Order.desc("createdAt"));
            default -> Sort.by("createdAt").descending();
        };
        Pageable pg = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), s);
        return complaints.findAll(spec, pg).map(ComplaintMapper::summary);
    }

    @Transactional
    public ComplaintDetail updateStatus(Long id, StatusUpdateRequest req, UserPrincipal me) {
        Complaint c = find(id);
        ComplaintStatus target = req.status();
        if (target == ComplaintStatus.REOPENED) throw new BadRequestException("Only the citizen can reopen a complaint");
        if (target == ComplaintStatus.RESOLVED) throw new BadRequestException("Use the resolve endpoint to resolve a complaint");
        if (target == ComplaintStatus.ASSIGNED && c.getDepartment() == null) {
            throw new BadRequestException("Assign a department first");
        }
        transition(c, target, req.remark(), user(me.id()));
        return ComplaintMapper.detail(complaints.saveAndFlush(c), true);
    }

    @Transactional
    public ComplaintDetail assign(Long id, AssignRequest req, UserPrincipal me) {
        Complaint c = find(id);
        Department d = departments.findById(req.departmentId()).orElseThrow(() -> new BadRequestException("Unknown department"));
        if (c.getStatus() == ComplaintStatus.RESOLVED) throw new BadRequestException("Complaint is already resolved");
        User admin = user(me.id());
        c.setDepartment(d);
        String remark = "Assigned to " + d.getName() + (req.remark() == null || req.remark().isBlank() ? "" : ": " + req.remark().trim());
        if (c.getStatus().canTransitionTo(ComplaintStatus.ASSIGNED)) {
            transition(c, ComplaintStatus.ASSIGNED, remark, admin);
        } else {
            c.addUpdate(ComplaintUpdate.of(c.getStatus(), c.getStatus(), remark, admin)); // re-assignment
        }
        return ComplaintMapper.detail(complaints.saveAndFlush(c), true);
    }

    @Transactional
    public ComplaintDetail resolve(Long id, String remark, List<MultipartFile> files, UserPrincipal me) {
        Complaint c = find(id);
        if (!c.getStatus().canTransitionTo(ComplaintStatus.RESOLVED)) {
            throw new BadRequestException("Complaint must be IN_PROGRESS before it can be resolved (current: " + c.getStatus() + ")");
        }
        List<MultipartFile> imgs = nonEmpty(files);
        if (requireResolutionPhoto && imgs.isEmpty()) {
            throw new BadRequestException("Upload at least one resolution photo as evidence before resolving");
        }
        if (imgs.size() > maxFiles) throw new BadRequestException("You can upload at most " + maxFiles + " images");
        imgs.forEach(storage::validate);
        for (MultipartFile f : imgs) attach(c, f, ImageType.RESOLUTION);
        Instant now = Instant.now();
        boolean late = c.getDueAt() != null && now.isAfter(c.getDueAt());
        if (late) c.setSlaBreached(true);
        String text = (remark == null || remark.isBlank() ? "Issue resolved" : remark.trim())
                + (late ? " (resolved after the SLA deadline)" : "");
        transition(c, ComplaintStatus.RESOLVED, text, user(me.id()));
        c.setResolvedAt(now);
        c.setCitizenVerified(null);
        c.setAutoClosed(false);
        return ComplaintMapper.detail(complaints.saveAndFlush(c), true);
    }

    @Transactional
    public ComplaintDetail overridePriority(Long id, PriorityOverrideRequest req, UserPrincipal me) {
        Complaint c = find(id);
        Priority ruleBased = PriorityService.toPriority(c.getPriorityScore());
        c.setPriority(req.priority());
        c.setPriorityReason("Set manually by admin to " + req.priority() + " (rule score " + c.getPriorityScore()
                + " = " + ruleBased + ")" + (req.reason() == null || req.reason().isBlank() ? "" : ": " + req.reason().trim()));
        c.addUpdate(ComplaintUpdate.of(c.getStatus(), c.getStatus(), "Priority set to " + req.priority(), user(me.id())));
        return ComplaintMapper.detail(complaints.saveAndFlush(c), true);
    }

    @Transactional(readOnly = true)
    public List<DuplicateCandidate> duplicatesOf(Long id) {
        return duplicates.findCandidates(find(id));
    }

    @Transactional(readOnly = true)
    public List<DuplicateGroup> duplicateGroups() {
        List<DuplicateGroup> out = new ArrayList<>();
        for (Complaint c : complaints.findByStatusNot(ComplaintStatus.RESOLVED)) {
            if (c.getDuplicateOf() != null) continue;
            List<DuplicateCandidate> cands = duplicates.findCandidates(c).stream()
                    .filter(d -> d.id() > c.getId()).toList(); // report each pair once, under the older complaint
            if (!cands.isEmpty()) out.add(new DuplicateGroup(ComplaintMapper.summary(c), cands));
        }
        return out;
    }

    @Transactional
    public ComplaintDetail markDuplicate(Long id, MarkDuplicateRequest req, UserPrincipal me) {
        if (id.equals(req.originalId())) throw new BadRequestException("A complaint cannot duplicate itself");
        Complaint c = find(id);
        Complaint original = find(req.originalId());
        c.setDuplicateOf(original);
        c.addUpdate(ComplaintUpdate.of(c.getStatus(), c.getStatus(),
                "Marked as duplicate of " + original.getComplaintCode(), user(me.id())));
        return ComplaintMapper.detail(complaints.saveAndFlush(c), true);
    }

    /** Admin changes a category's target resolution time; open deadlines are recalculated immediately. */
    @Transactional
    public CategoryResponse updateCategorySla(Long categoryId, double hours) {
        IssueCategory cat = categories.findById(categoryId).orElseThrow(() -> new NotFoundException("Category not found"));
        cat.setSlaMinutes((int) Math.max(1, Math.round(hours * 60)));
        categories.save(cat);
        for (Complaint c : complaints.findByCategoryIdAndStatusNot(categoryId, ComplaintStatus.RESOLVED)) {
            SlaService.recompute(c);
        }
        runMaintenance();
        return MetaService.toResponse(cat);
    }

    /**
     * Accountability job (runs every few minutes and on demand):
     * 1. gives old complaints an SLA deadline,
     * 2. flags newly overdue complaints and escalates their priority,
     * 3. auto-closes resolutions the citizen never verified (marked UNVERIFIED),
     * 4. re-scores open complaints (age grows over time).
     */
    @Transactional
    public MaintenanceResult runMaintenance() {
        Instant now = Instant.now();
        User system = systemUser();

        int backfilled = 0;
        for (Complaint c : complaints.findByDueAtIsNull()) {
            SlaService.startClock(c, c.getCreatedAt());
            if (c.getStatus() == ComplaintStatus.RESOLVED && c.getResolvedAt() != null && c.getResolvedAt().isAfter(c.getDueAt())) {
                c.setSlaBreached(true);
            }
            backfilled++;
        }

        int newlyOverdue = 0, rescored = 0;
        for (Complaint c : complaints.findByStatusNot(ComplaintStatus.RESOLVED)) {
            if (c.isOverdue(now) && !alreadyFlagged(c)) {
                c.setSlaBreached(true);
                c.addUpdate(ComplaintUpdate.of(c.getStatus(), c.getStatus(),
                        SLA_MISSED + " (target " + fmtHours(c.getCategory().getSlaMinutes()) + ") - priority escalated", system));
                newlyOverdue++;
            }
            if (!isManual(c)) {
                applyPriority(c, c.getId());
                rescored++;
            }
        }

        Instant cutoff = now.minus(Duration.ofMinutes(verifyWindowMinutes));
        int closed = 0;
        for (Complaint c : complaints.findByStatusAndCitizenVerifiedIsNullAndAutoClosedFalseAndResolvedAtBefore(ComplaintStatus.RESOLVED, cutoff)) {
            c.setAutoClosed(true);
            c.addUpdate(ComplaintUpdate.of(ComplaintStatus.RESOLVED, ComplaintStatus.RESOLVED,
                    AUTO_CLOSED + ": the citizen did not confirm within " + fmtHours((int) verifyWindowMinutes)
                            + ". This resolution is not counted as verified.", system));
            closed++;
        }
        complaints.flush();
        return new MaintenanceResult(backfilled, newlyOverdue, closed, rescored, now);
    }

    // ------------------------------------------------------------------ helpers

    void transition(Complaint c, ComplaintStatus target, String remark, User by) {
        ComplaintStatus from = c.getStatus();
        if (!from.canTransitionTo(target)) {
            throw new BadRequestException("Invalid status change from " + from + " to " + target);
        }
        c.setStatus(target);
        c.addUpdate(ComplaintUpdate.of(from, target, remark == null || remark.isBlank() ? null : remark.trim(), by));
    }

    private static boolean alreadyFlagged(Complaint c) {
        return c.getUpdates().stream().anyMatch(u -> u.getRemark() != null && u.getRemark().startsWith(SLA_MISSED)
                && (c.getSlaStartAt() == null || !u.getCreatedAt().isBefore(c.getSlaStartAt())));
    }

    private static boolean isManual(Complaint c) {
        return c.getPriorityReason() != null && c.getPriorityReason().startsWith("Set manually");
    }

    static String fmtHours(int minutes) {
        if (minutes < 60) return minutes + " min";
        if (minutes % 1440 == 0) return (minutes / 1440) + (minutes == 1440 ? " day" : " days");
        if (minutes % 60 == 0) return (minutes / 60) + " h";
        return String.format("%.1f h", minutes / 60.0);
    }

    private void applyPriority(Complaint c, Long excludeId) {
        Instant now = Instant.now();
        int nearby = duplicates.countNearbyOpen(c.getCategory().getId(), c.getLatitude(), c.getLongitude(), excludeId);
        PriorityService.Result r = priorityService.calculate(c.getCategory().getSeverityWeight(), c.getImpactLevel(),
                nearby, c.getSupportCount(), c.isOverdue(now), c.getCreatedAt(), now);
        c.setPriority(r.priority());
        c.setPriorityScore(r.score());
        c.setPriorityReason(r.reason());
    }

    private void attach(Complaint c, MultipartFile f, ImageType type) {
        FileStorageService.StoredFile s = storage.store(f, "complaints/" + c.getId());
        ComplaintImage img = new ComplaintImage();
        img.setFileName(s.fileName());
        img.setUrl(s.url());
        img.setContentType(s.contentType());
        img.setSizeBytes(s.size());
        img.setImageType(type);
        c.addImage(img);
    }

    private static List<MultipartFile> nonEmpty(List<MultipartFile> files) {
        return files == null ? List.of() : files.stream().filter(f -> f != null && !f.isEmpty()).toList();
    }

    private Complaint ownedResolved(Long id, UserPrincipal me) {
        Complaint c = find(id);
        if (!c.getReporter().getId().equals(me.id())) throw new ForbiddenException("Only the reporter can verify this complaint");
        if (c.getStatus() != ComplaintStatus.RESOLVED) throw new BadRequestException("Complaint is not resolved yet");
        if (Boolean.TRUE.equals(c.getCitizenVerified())) throw new BadRequestException("Resolution already confirmed");
        return c;
    }

    private User systemUser() {
        return users.findByEmailIgnoreCase(DataSeeder.SYSTEM_EMAIL)
                .orElseGet(() -> users.findAll().stream().filter(u -> u.getRole() == Role.ADMIN).findFirst()
                        .orElseThrow(() -> new IllegalStateException("No admin/system user found")));
    }

    private Complaint find(Long id) {
        return complaints.findById(id).orElseThrow(() -> new NotFoundException("Complaint not found: " + id));
    }

    private User user(Long id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
    }
}
