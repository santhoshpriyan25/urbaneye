package com.civicpulse.controller;

import com.civicpulse.dto.ComplaintDtos.*;
import com.civicpulse.dto.DashboardDtos.AdminDashboard;
import com.civicpulse.dto.DashboardDtos.DepartmentScore;
import com.civicpulse.dto.MetaDtos.CategoryResponse;
import com.civicpulse.entity.ComplaintStatus;
import com.civicpulse.entity.Priority;
import com.civicpulse.security.CurrentUser;
import com.civicpulse.service.ComplaintService;
import com.civicpulse.service.DashboardService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Admin-only endpoints. Protected by URL rule (/api/admin/**) AND @PreAuthorize. */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final ComplaintService service;
    private final DashboardService dashboard;

    public AdminController(ComplaintService service, DashboardService dashboard) {
        this.service = service;
        this.dashboard = dashboard;
    }

    @GetMapping("/dashboard")
    public AdminDashboard dashboard() {
        return dashboard.admin();
    }

    @GetMapping("/complaints")
    public Page<ComplaintSummary> list(@RequestParam(required = false) ComplaintStatus status,
                                       @RequestParam(required = false) Long categoryId,
                                       @RequestParam(required = false) Priority priority,
                                       @RequestParam(required = false) Long departmentId,
                                       @RequestParam(required = false) String q,
                                       @RequestParam(required = false) Boolean overdue,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size,
                                       @RequestParam(defaultValue = "newest") String sort) {
        return service.search(status, categoryId, priority, departmentId, q, overdue, page, size, sort);
    }

    @GetMapping("/complaints/{id}")
    public ComplaintDetail get(@PathVariable Long id) {
        return service.get(id, CurrentUser.get());
    }

    @PatchMapping("/complaints/{id}/status")
    public ComplaintDetail status(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest req) {
        return service.updateStatus(id, req, CurrentUser.get());
    }

    @PatchMapping("/complaints/{id}/assign")
    public ComplaintDetail assign(@PathVariable Long id, @Valid @RequestBody AssignRequest req) {
        return service.assign(id, req, CurrentUser.get());
    }

    @PatchMapping("/complaints/{id}/priority")
    public ComplaintDetail priority(@PathVariable Long id, @Valid @RequestBody PriorityOverrideRequest req) {
        return service.overridePriority(id, req, CurrentUser.get());
    }

    /** multipart/form-data: optional "remark" field + optional "images" (resolution evidence). */
    @PostMapping(value = "/complaints/{id}/resolve", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE, MediaType.APPLICATION_FORM_URLENCODED_VALUE})
    public ComplaintDetail resolve(@PathVariable Long id,
                                   @RequestParam(value = "remark", required = false) String remark,
                                   @RequestPart(value = "images", required = false) List<MultipartFile> images) {
        return service.resolve(id, remark, images, CurrentUser.get());
    }

    @GetMapping("/complaints/{id}/duplicates")
    public List<DuplicateCandidate> duplicates(@PathVariable Long id) {
        return service.duplicatesOf(id);
    }

    @PatchMapping("/complaints/{id}/duplicate-of")
    public ComplaintDetail markDuplicate(@PathVariable Long id, @Valid @RequestBody MarkDuplicateRequest req) {
        return service.markDuplicate(id, req, CurrentUser.get());
    }

    @GetMapping("/duplicates")
    public List<DuplicateGroup> duplicateGroups() {
        return service.duplicateGroups();
    }

    /** Department accountability scorecard. */
    @GetMapping("/departments/scorecard")
    public List<DepartmentScore> scorecard() {
        return dashboard.scorecard();
    }

    /** Change a category's target resolution time (SLA). */
    @PatchMapping("/categories/{id}/sla")
    public CategoryResponse updateSla(@PathVariable Long id, @Valid @RequestBody SlaUpdateRequest req) {
        return service.updateCategorySla(id, req.slaHours());
    }

    /** Run the accountability check now (overdue flags, escalation, auto-close). Normally runs every 5 minutes. */
    @PostMapping("/maintenance/run")
    public MaintenanceResult runMaintenance() {
        return service.runMaintenance();
    }
}
