package com.complaintmanagement.controller;

import com.complaintmanagement.dto.Dtos.ComplaintReq;
import com.complaintmanagement.dto.Dtos.ComplaintView;
import com.complaintmanagement.dto.Dtos.StatusReq;
import com.complaintmanagement.model.Role;
import com.complaintmanagement.service.ComplaintService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import java.nio.charset.StandardCharsets;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ComplaintController {
    private final ComplaintService service;

    // new form: details as JSON part "data" + optional file part "file"
    @PostMapping(value = "/complaints", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CUSTOMER')")
    public ComplaintView createWithFile(@Valid @RequestPart("data") ComplaintReq req,
                                        @RequestPart(value = "file", required = false) MultipartFile file,
                                        Authentication auth) {
        return service.create(auth.getName(), req, file);
    }

    // old style: plain JSON without a file (still works)
    @PostMapping(value = "/complaints", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('CUSTOMER')")
    public ComplaintView create(@Valid @RequestBody ComplaintReq req, Authentication auth) {
        return service.create(auth.getName(), req, null);
    }

    @GetMapping("/complaints/{id}/attachment")
    public ResponseEntity<org.springframework.core.io.Resource> attachment(@PathVariable Long id, Authentication auth) {
        ComplaintService.Attachment a = service.attachment(id, auth.getName(), roleOf(auth));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(a.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(a.name(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(a.file());
    }

    @GetMapping("/complaints")
    public List<ComplaintView> list(Authentication auth) {
        return service.list(auth.getName(), roleOf(auth));
    }

    @PatchMapping("/complaints/{id}/status")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    public ComplaintView updateStatus(@PathVariable Long id, @Valid @RequestBody StatusReq req, Authentication auth) {
        return service.updateStatus(id, req.status(), auth.getName(), roleOf(auth));
    }

    @PatchMapping("/complaints/{id}/assign/{agentId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ComplaintView assign(@PathVariable Long id, @PathVariable Long agentId) {
        return service.assign(id, agentId);
    }

    @GetMapping("/dashboard/stats")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    public Map<String, Object> stats() {
        return service.stats();
    }

    private Role roleOf(Authentication auth) {
        String authority = auth.getAuthorities().iterator().next().getAuthority(); // e.g. ROLE_AGENT
        return Role.valueOf(authority.substring(5));
    }
}