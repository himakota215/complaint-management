package com.complaintmanagement.controller;

import com.complaintmanagement.dto.Dtos.AgentView;
import com.complaintmanagement.model.Role;
import com.complaintmanagement.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserController {
    private final UserRepository users;

    @GetMapping("/agents")
    @PreAuthorize("hasAnyRole('AGENT','ADMIN')")
    public List<AgentView> agents() {
        return users.findByRole(Role.AGENT).stream()
                .map(u -> new AgentView(u.getId(), u.getName(), u.getEmail())).toList();
    }
}
