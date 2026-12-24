package com.complaintmanagement.service;

import com.complaintmanagement.dto.Dtos.ComplaintReq;
import com.complaintmanagement.dto.Dtos.ComplaintView;
import com.complaintmanagement.model.*;
import com.complaintmanagement.repo.ComplaintRepository;
import com.complaintmanagement.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ComplaintService {
    public static final List<Status> OPEN = List.of(
            Status.NEW, Status.ASSIGNED, Status.IN_PROGRESS, Status.PENDING_CUSTOMER);

    private final ComplaintRepository complaints;
    private final UserRepository users;
    private final FileStorageService files;

    public record Attachment(Resource file, String name, String contentType) {}

    // ---- rule tables (keep them simple: edit these to change behaviour) ----
    private static final Map<String, List<String>> KEYWORDS = new LinkedHashMap<>();
    static {
        KEYWORDS.put("BILLING", List.of("bill", "charge", "refund", "payment", "recharge", "invoice", "deduct"));
        KEYWORDS.put("NETWORK", List.of("network", "signal", "internet", "call drop", "coverage", "outage", "tower", "no service", "slow"));
        KEYWORDS.put("SIM", List.of("sim", "activat", "kyc", "port", "blocked"));
        KEYWORDS.put("ROAMING", List.of("roaming", "international", "abroad"));
        KEYWORDS.put("DATA_PLAN", List.of("plan", "data", "pack", "validity", "offer", "balance"));
    }
    private static final List<String> URGENT = List.of("outage", "no service", "not working", "urgent", "fraud", "emergency", "stolen");
    private static final List<String> LOW_WORDS = List.of("feedback", "suggestion", "query", "information");

    // ---- create a complaint (the main workflow) ----
    @Transactional
    public ComplaintView create(String email, ComplaintReq req, MultipartFile file) {
        boolean hasFile = files.present(file);
        if (hasFile) files.validate(file); // reject a bad file before anything is saved

        User customer = users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        String text = (req.title() + " " + req.title() + " " + req.description()).toLowerCase(); // title counts double

        Complaint c = new Complaint();
        c.setTitle(req.title());
        c.setDescription(req.description());
        c.setChannel(req.channel() == null || req.channel().isBlank() ? "WEB" : req.channel().toUpperCase());
        c.setCustomer(customer);
        c.setCategory(categorize(text));
        c.setPriority(priorityOf(text));

        // duplicate detection: same customer + same category, still open, within 24 hours
        complaints.findFirstByCustomerAndCategoryAndStatusInAndCreatedAtAfterOrderByCreatedAtAsc(
                        customer, c.getCategory(), OPEN, LocalDateTime.now().minusHours(24))
                .ifPresent(original -> c.setDuplicateOf(original.getTicketNo()));

        // SLA deadline
        c.setSlaDueAt(LocalDateTime.now().plusHours(slaHours(c.getPriority())));

        // automatic assignment: agent with the fewest open complaints
        pickAgent().ifPresent(agent -> {
            c.setAssignedAgent(agent);
            c.setStatus(Status.ASSIGNED);
        });

        Complaint saved = complaints.save(c);
        if (hasFile) { // if saving the file fails, the whole complaint is rolled back
            FileStorageService.Stored stored = files.store(file);
            saved.setAttachmentName(stored.originalName());
            saved.setAttachmentPath(stored.storedName());
            saved.setAttachmentType(stored.contentType());
        }
        saved.setTicketNo(String.format("CMP-%d-%05d", Year.now().getValue(), saved.getId()));
        return toView(saved);
    }

    // ---- list: each role sees different complaints ----
    @Transactional(readOnly = true)
    public List<ComplaintView> list(String email, Role role) {
        User me = users.findByEmail(email).orElseThrow();
        List<Complaint> result = switch (role) {
            case CUSTOMER -> complaints.findByCustomerOrderByCreatedAtDesc(me);
            case AGENT -> complaints.findByAssignedAgentOrderByCreatedAtDesc(me);
            case ADMIN -> complaints.findAllByOrderByCreatedAtDesc();
        };
        return result.stream().map(this::toView).toList();
    }

    // ---- download an attachment: owner, assigned agent or admin only ----
    @Transactional(readOnly = true)
    public Attachment attachment(Long id, String email, Role role) {
        Complaint c = find(id);
        boolean allowed = switch (role) {
            case ADMIN -> true;
            case CUSTOMER -> c.getCustomer().getEmail().equals(email);
            case AGENT -> c.getAssignedAgent() != null && c.getAssignedAgent().getEmail().equals(email);
        };
        if (!allowed) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot open this attachment");
        if (c.getAttachmentPath() == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No attachment on this complaint");
        return new Attachment(files.load(c.getAttachmentPath()), c.getAttachmentName(), c.getAttachmentType());
    }

    // ---- status change with workflow validation ----
    @Transactional
    public ComplaintView updateStatus(Long id, Status next, String email, Role role) {
        Complaint c = find(id);
        if (role == Role.AGENT && (c.getAssignedAgent() == null || !c.getAssignedAgent().getEmail().equals(email))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This complaint is not assigned to you");
        }
        if (!c.getStatus().canMoveTo(next)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot move from " + c.getStatus() + " to " + next);
        }
        c.setStatus(next);
        if (next == Status.RESOLVED) c.setResolvedAt(LocalDateTime.now());
        if (next == Status.IN_PROGRESS) c.setResolvedAt(null); // re-opened
        return toView(c);
    }

    // ---- admin: manual (re)assignment ----
    @Transactional
    public ComplaintView assign(Long id, Long agentId) {
        Complaint c = find(id);
        User agent = users.findById(agentId)
                .filter(u -> u.getRole() == Role.AGENT)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Agent not found"));
        c.setAssignedAgent(agent);
        if (c.getStatus() == Status.NEW) c.setStatus(Status.ASSIGNED);
        return toView(c);
    }

    // ---- dashboard numbers ----
    @Transactional(readOnly = true)
    public Map<String, Object> stats() {
        List<Complaint> all = complaints.findAll();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("total", all.size());
        out.put("escalated", complaints.countByEscalatedTrue());
        out.put("duplicates", all.stream().filter(x -> x.getDuplicateOf() != null).count());
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (Status s : Status.values()) byStatus.put(s.name(), complaints.countByStatus(s));
        out.put("byStatus", byStatus);
        out.put("byCategory", all.stream().collect(
                Collectors.groupingBy(Complaint::getCategory, TreeMap::new, Collectors.counting())));
        return out;
    }

    // ---- helpers ----
    private Complaint find(Long id) {
        return complaints.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Complaint not found"));
    }

    private String categorize(String text) {
        String best = "OTHER";
        int bestScore = 0;
        for (var entry : KEYWORDS.entrySet()) {
            int score = 0;
            for (String kw : entry.getValue()) {
                if (Pattern.compile("\\b" + Pattern.quote(kw)).matcher(text).find()) score++;
            }
            if (score > bestScore) {
                bestScore = score;
                best = entry.getKey();
            }
        }
        return best;
    }

    private String priorityOf(String text) {
        if (URGENT.stream().anyMatch(text::contains)) return "HIGH";
        if (LOW_WORDS.stream().anyMatch(text::contains)) return "LOW";
        return "MEDIUM";
    }

    private int slaHours(String priority) {
        return switch (priority) {
            case "HIGH" -> 4;
            case "LOW" -> 48;
            default -> 24;
        };
    }

    private Optional<User> pickAgent() {
        return users.findByRole(Role.AGENT).stream()
                .min(Comparator.comparingLong(a -> complaints.countByAssignedAgentAndStatusIn(a, OPEN)));
    }

    private ComplaintView toView(Complaint c) {
        User a = c.getAssignedAgent();
        return new ComplaintView(c.getId(), c.getTicketNo(), c.getTitle(), c.getDescription(),
                c.getCategory(), c.getChannel(), c.getPriority(), c.getStatus().name(),
                c.getCustomer().getName(), a == null ? null : a.getId(), a == null ? null : a.getName(),
                c.getDuplicateOf(), c.getCreatedAt(), c.getSlaDueAt(), c.isEscalated(),
                c.getAttachmentName());
    }
}