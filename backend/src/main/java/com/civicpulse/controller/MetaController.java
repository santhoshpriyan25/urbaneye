package com.civicpulse.controller;

import com.civicpulse.dto.MetaDtos.*;
import com.civicpulse.service.MetaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class MetaController {
    private final MetaService meta;

    public MetaController(MetaService meta) {
        this.meta = meta;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "time", Instant.now().toString());
    }

    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return meta.categories();
    }

    @GetMapping("/departments")
    public List<DepartmentResponse> departments() {
        return meta.departments();
    }
}
