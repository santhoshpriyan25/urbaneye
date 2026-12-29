package com.civicpulse.repository;

import com.civicpulse.entity.Complaint;
import com.civicpulse.entity.ComplaintStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.Instant;
import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaint, Long>, JpaSpecificationExecutor<Complaint> {
    List<Complaint> findByReporterIdOrderByCreatedAtDesc(Long reporterId);
    List<Complaint> findByCategoryIdAndCreatedAtBetween(Long categoryId, Instant from, Instant to);
    List<Complaint> findByCategoryIdAndCreatedAtAfter(Long categoryId, Instant from);
    List<Complaint> findByCategoryIdAndStatusNot(Long categoryId, ComplaintStatus status);
    List<Complaint> findByStatusNot(ComplaintStatus status);
    List<Complaint> findByDueAtIsNull();
    List<Complaint> findByStatusAndCitizenVerifiedIsNullAndAutoClosedFalseAndResolvedAtBefore(ComplaintStatus status, Instant cutoff);
    List<Complaint> findAllByOrderByCreatedAtDesc();
}
