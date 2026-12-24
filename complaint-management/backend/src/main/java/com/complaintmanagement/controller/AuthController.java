package com.complaintmanagement.controller;

import com.complaintmanagement.dto.Dtos.AuthRes;
import com.complaintmanagement.dto.Dtos.LoginReq;
import com.complaintmanagement.dto.Dtos.RegisterReq;
import com.complaintmanagement.model.Role;
import com.complaintmanagement.model.User;
import com.complaintmanagement.repo.UserRepository;
import com.complaintmanagement.security.JwtUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtUtil jwtUtil;

    @PostMapping("/register")
    public AuthRes register(@Valid @RequestBody RegisterReq req) {
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }
        // public registration always creates a CUSTOMER
        User u = users.save(new User(req.name().trim(), email, encoder.encode(req.password()), Role.CUSTOMER));
        return response(u);
    }

    @PostMapping("/login")
    public AuthRes login(@Valid @RequestBody LoginReq req) {
        User u = users.findByEmail(req.email().trim().toLowerCase())
                .filter(x -> encoder.matches(req.password(), x.getPassword()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        return response(u);
    }

    private AuthRes response(User u) {
        return new AuthRes(jwtUtil.generate(u.getEmail(), u.getRole().name()), u.getName(), u.getEmail(), u.getRole().name());
    }
}
