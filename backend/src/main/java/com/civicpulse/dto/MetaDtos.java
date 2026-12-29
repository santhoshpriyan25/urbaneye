package com.civicpulse.dto;

public final class MetaDtos {
    private MetaDtos() {}

    public record CategoryResponse(Long id, String code, String name, int severityWeight, String description,
                                   Long defaultDepartmentId, int slaMinutes, double slaHours) {}

    public record DepartmentResponse(Long id, String name, String description, String contactEmail) {}
}
