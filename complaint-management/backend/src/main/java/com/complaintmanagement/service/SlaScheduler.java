package com.complaintmanagement.service;

import com.complaintmanagement.model.Complaint;
import com.complaintmanagement.repo.ComplaintRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

// Runs every minute: escalates open complaints that missed their SLA deadline
@Component
@RequiredArgsConstructor
public class SlaScheduler {
    private final ComplaintRepository complaints;

    @Scheduled(fixedRate = 60_000)
    @Transactional
    public void checkSla() {
        for (Complaint c : complaints.findByStatusInAndSlaDueAtBeforeAndEscalatedFalse(
                ComplaintService.OPEN, LocalDateTime.now())) {
            c.setEscalated(true);
            c.setPriority("HIGH");
            System.out.println(">>> SLA breached, escalated: " + c.getTicketNo());
        }
    }
}
