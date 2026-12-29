package com.civicpulse.config;

import com.civicpulse.entity.*;
import com.civicpulse.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Idempotent seed of departments, categories, the admin account and a demo citizen. */
@Component
public class DataSeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    /** Account used to sign automatic history entries (overdue, auto-close). It cannot be logged into. */
    public static final String SYSTEM_EMAIL = "system@civicpulse.local";

    private final DepartmentRepository departments;
    private final IssueCategoryRepository categories;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String adminEmail;
    private final String adminPassword;
    private final boolean demoCitizen;

    public DataSeeder(DepartmentRepository departments, IssueCategoryRepository categories, UserRepository users,
                      PasswordEncoder encoder,
                      @Value("${app.seed.admin-email}") String adminEmail,
                      @Value("${app.seed.admin-password}") String adminPassword,
                      @Value("${app.seed.demo-citizen}") boolean demoCitizen) {
        this.departments = departments;
        this.categories = categories;
        this.users = users;
        this.encoder = encoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.demoCitizen = demoCitizen;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Department roads = dept("Roads & Highways", "Road repair, potholes and footpaths", "roads@city.gov");
        Department sanitation = dept("Sanitation", "Garbage collection and street cleaning", "sanitation@city.gov");
        Department water = dept("Water Supply", "Pipelines, leakage and water supply", "water@city.gov");
        Department drainage = dept("Drainage & Sewerage", "Storm drains and sewer lines", "drainage@city.gov");
        Department electrical = dept("Electrical", "Streetlights and public electrical fixtures", "electrical@city.gov");
        Department general = dept("General Administration", "Other civic issues", "admin@city.gov");

        // SLA targets (hours): how long each department has to resolve a complaint
        cat("ROAD_DAMAGE", "Road Damage", 4, "Potholes, cracks and damaged roads", roads, 72);
        cat("GARBAGE", "Garbage", 3, "Overflowing bins and uncollected waste", sanitation, 24);
        cat("WATER_LEAKAGE", "Water Leakage", 4, "Leaking pipes and water wastage", water, 24);
        cat("DRAINAGE", "Drainage", 4, "Blocked or overflowing drains", drainage, 48);
        cat("STREETLIGHT", "Streetlight", 2, "Broken or non-functional streetlights", electrical, 72);
        cat("OTHER", "Other", 1, "Any other civic issue", general, 120);

        user("UrbanEye Admin", adminEmail, adminPassword, Role.ADMIN);
        user("UrbanEye System", SYSTEM_EMAIL, java.util.UUID.randomUUID() + "Aa1!", Role.ADMIN);
        if (demoCitizen) user("Demo Citizen", "citizen@civicpulse.local", "Citizen@123", Role.CITIZEN);
    }

    private Department dept(String name, String desc, String email) {
        return departments.findByName(name).orElseGet(() -> departments.save(new Department(name, desc, email)));
    }

    private void cat(String code, String name, int weight, String desc, Department d, int slaHours) {
        var existing = categories.findByCode(code);
        if (existing.isPresent()) {
            // upgrade older databases that only have the column default (72 h)
            IssueCategory c = existing.get();
            if (c.getSlaMinutes() <= 0 || (c.getSlaMinutes() == 4320 && slaHours != 72)) {
                c.setSlaMinutes(slaHours * 60);
                categories.save(c);
            }
            return;
        }
        IssueCategory c = new IssueCategory();
        c.setCode(code);
        c.setName(name);
        c.setSeverityWeight(weight);
        c.setDescription(desc);
        c.setDefaultDepartment(d);
        c.setSlaMinutes(slaHours * 60);
        categories.save(c);
    }

    private void user(String name, String email, String password, Role role) {
        if (users.existsByEmailIgnoreCase(email)) return;
        User u = new User();
        u.setFullName(name);
        u.setEmail(email.toLowerCase());
        u.setPasswordHash(encoder.encode(password));
        u.setRole(role);
        users.save(u);
        log.info("Seeded {} account: {}", role, email);
    }
}
