package com.complaintmanagement.repo;

import com.complaintmanagement.model.Complaint;
import com.complaintmanagement.model.Status;
import com.complaintmanagement.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    List<Complaint> findAllByOrderByCreatedAtDesc();
    List<Complaint> findByCustomerOrderByCreatedAtDesc(User customer);
    List<Complaint> findByAssignedAgentOrderByCreatedAtDesc(User agent);

    long countByAssignedAgentAndStatusIn(User agent, Collection<Status> statuses);
    long countByStatus(Status status);
    long countByEscalatedTrue();

    // duplicate detection: same customer + same category, still open, recent
    Optional<Complaint> findFirstByCustomerAndCategoryAndStatusInAndCreatedAtAfterOrderByCreatedAtAsc(
            User customer, String category, Collection<Status> statuses, LocalDateTime after);

    // SLA monitoring: open complaints past their deadline that are not yet escalated
    List<Complaint> findByStatusInAndSlaDueAtBeforeAndEscalatedFalse(
            Collection<Status> statuses, LocalDateTime now);
}
