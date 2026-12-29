package com.civicpulse.controller;

import com.civicpulse.dto.DashboardDtos.PublicOverview;
import com.civicpulse.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** No login needed. Contains no names, emails or photos. */
@RestController
@RequestMapping("/api/public")
public class PublicController {
    private final DashboardService dashboard;

    public PublicController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping("/overview")
    public PublicOverview overview() {
        return dashboard.publicOverview();
    }
}
