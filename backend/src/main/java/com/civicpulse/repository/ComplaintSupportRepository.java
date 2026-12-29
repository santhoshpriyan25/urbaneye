package com.civicpulse.repository;

import com.civicpulse.entity.ComplaintSupport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ComplaintSupportRepository extends JpaRepository<ComplaintSupport, Long> {
    boolean existsByComplaintIdAndUserId(Long complaintId, Long userId);
    Optional<ComplaintSupport> findByComplaintIdAndUserId(Long complaintId, Long userId);
    List<ComplaintSupport> findByUserIdOrderByCreatedAtDesc(Long userId);
}
