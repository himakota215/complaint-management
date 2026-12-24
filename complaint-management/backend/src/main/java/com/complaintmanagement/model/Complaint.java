package com.complaintmanagement.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "complaints")
@Getter @Setter @NoArgsConstructor
public class Complaint {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String ticketNo;

    private String title;

    @Column(length = 2000)
    private String description;

    private String category;   // BILLING, NETWORK, SIM, ROAMING, DATA_PLAN, OTHER
    private String channel;    // WEB, CALL, EMAIL, SMS, APP
    private String priority;   // LOW, MEDIUM, HIGH

    @Enumerated(EnumType.STRING)
    private Status status = Status.NEW;

    @ManyToOne(optional = false)
    private User customer;

    @ManyToOne
    private User assignedAgent;

    // optional attachment (screenshot, bill, PDF...). The file itself lives on disk, only its details are in the DB.
    private String attachmentName;   // original file name, shown to users
    private String attachmentPath;   // random name on disk (never the user's file name)
    private String attachmentType;   // content type sent back on download

    private String duplicateOf;           // ticket number of the original complaint
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime slaDueAt;
    private boolean escalated = false;
    private LocalDateTime resolvedAt;
}