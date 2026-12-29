package com.civicpulse.service;

import com.civicpulse.dto.MetaDtos.*;
import com.civicpulse.entity.IssueCategory;
import com.civicpulse.repository.DepartmentRepository;
import com.civicpulse.repository.IssueCategoryRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MetaService {
    private final IssueCategoryRepository categories;
    private final DepartmentRepository departments;

    public MetaService(IssueCategoryRepository categories, DepartmentRepository departments) {
        this.categories = categories;
        this.departments = departments;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> categories() {
        return categories.findAll(Sort.by("id")).stream().map(MetaService::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> departments() {
        return departments.findAll(Sort.by("name")).stream()
                .map(d -> new DepartmentResponse(d.getId(), d.getName(), d.getDescription(), d.getContactEmail())).toList();
    }

    public static CategoryResponse toResponse(IssueCategory c) {
        return new CategoryResponse(c.getId(), c.getCode(), c.getName(), c.getSeverityWeight(), c.getDescription(),
                c.getDefaultDepartment() == null ? null : c.getDefaultDepartment().getId(),
                c.getSlaMinutes(), SlaService.hours(c.getSlaMinutes()));
    }
}
