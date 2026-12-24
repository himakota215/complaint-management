package com.complaintmanagement.dto;

import com.complaintmanagement.model.Status;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class Dtos {
    public record RegisterReq(@NotBlank String name,
                              @NotBlank @Email String email,
                              @NotBlank @Size(min = 6, message = "Password must be at least 6 characters") String password) {}

    public record LoginReq(@NotBlank String email, @NotBlank String password) {}

    public record AuthRes(String token, String name, String email, String role) {}

    public record ComplaintReq(@NotBlank @Size(max = 200) String title,
                               @NotBlank @Size(min = 10, max = 2000, message = "Description must be 10-2000 characters") String description,
                               String channel) {}

    public record StatusReq(@NotNull Status status) {}

    public record AgentView(Long id, String name, String email) {}

    public record ComplaintView(Long id, String ticketNo, String title, String description,
                                String category, String channel, String priority, String status,
                                String customerName, Long agentId, String agentName, String duplicateOf,
                                LocalDateTime createdAt, LocalDateTime slaDueAt, boolean escalated,
                                String attachmentName) {}
}