package com.enterprise.cms.repository;

import com.enterprise.cms.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    List<Complaint> findByCreatedByOrderByCreatedAtDesc(AppUser user);
    List<Complaint> findByAssignedToOrderByCreatedAtDesc(AppUser staff);
    List<Complaint> findAllByOrderByCreatedAtDesc();
    long countByStatus(ComplaintStatus status);
    long countByPriority(Priority priority);
    long countByAnonymousTrue();

    @Query("SELECT c FROM Complaint c WHERE c.assignedTo IS NULL ORDER BY c.createdAt DESC")
    List<Complaint> findUnassigned();

    // For admin: find all anonymous complaints by a user (token-based cross-reference)
    List<Complaint> findByAnonymousTokenOrderByCreatedAtDesc(String token);
}
