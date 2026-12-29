package com.civicpulse.controller;

import com.civicpulse.dto.ComplaintDtos.*;
import com.civicpulse.dto.DashboardDtos.CitizenDashboard;
import com.civicpulse.security.CurrentUser;
import com.civicpulse.service.ComplaintService;
import com.civicpulse.service.DashboardService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Citizen-facing endpoints (any authenticated user; ownership checked in the service). */
@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {
    private final ComplaintService service;
    private final DashboardService dashboard;

    public ComplaintController(ComplaintService service, DashboardService dashboard) {
        this.service = service;
        this.dashboard = dashboard;
    }

    /** multipart/form-data: part "data" (JSON) + optional parts "images". */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ComplaintDetail create(@Valid @RequestPart("data") CreateComplaintRequest data,
                                  @RequestPart(value = "images", required = false) List<MultipartFile> images) {
        return service.create(data, images, CurrentUser.get());
    }

    /** JSON-only variant (no photos), handy for Postman. */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ComplaintDetail createJson(@Valid @RequestBody CreateComplaintRequest data) {
        return service.create(data, List.of(), CurrentUser.get());
    }

    @GetMapping("/mine")
    public List<ComplaintSummary> mine() {
        return service.mine(CurrentUser.get());
    }

    @GetMapping("/supported")
    public List<ComplaintSummary> supported() {
        return service.supported(CurrentUser.get());
    }

    @GetMapping("/dashboard")
    public CitizenDashboard myDashboard() {
        return dashboard.citizen(CurrentUser.get().id());
    }

    /** Open complaints near a point, used to suggest "me too" instead of a duplicate report. */
    @GetMapping("/nearby")
    public List<NearbyComplaint> nearby(@RequestParam double lat, @RequestParam double lng,
                                        @RequestParam(required = false) Long categoryId) {
        return service.nearby(categoryId, lat, lng, CurrentUser.get());
    }

    @GetMapping("/{id}")
    public ComplaintDetail get(@PathVariable Long id) {
        return service.get(id, CurrentUser.get());
    }

    @PostMapping(value = "/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ComplaintDetail addImages(@PathVariable Long id, @RequestPart("images") List<MultipartFile> images) {
        return service.addImages(id, images, CurrentUser.get());
    }

    @PostMapping("/{id}/support")
    public ComplaintDetail support(@PathVariable Long id) {
        return service.support(id, CurrentUser.get());
    }

    @DeleteMapping("/{id}/support")
    public ComplaintDetail unsupport(@PathVariable Long id) {
        return service.unsupport(id, CurrentUser.get());
    }

    @PostMapping("/{id}/confirm")
    public ComplaintDetail confirm(@PathVariable Long id, @Valid @RequestBody(required = false) ConfirmRequest req) {
        return service.confirm(id, req, CurrentUser.get());
    }

    @PostMapping("/{id}/reopen")
    public ComplaintDetail reopen(@PathVariable Long id, @Valid @RequestBody ReopenRequest req) {
        return service.reopen(id, req, CurrentUser.get());
    }
}
