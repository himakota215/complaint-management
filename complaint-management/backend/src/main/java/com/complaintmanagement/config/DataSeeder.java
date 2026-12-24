package com.complaintmanagement.config;

import com.complaintmanagement.model.Role;
import com.complaintmanagement.model.User;
import com.complaintmanagement.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Creates demo users the first time the app starts
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    @Override
    public void run(String... args) {
        if (users.count() > 0) return;
        users.save(new User("Admin", "admin@complaint.com", encoder.encode("admin123"), Role.ADMIN));
        users.save(new User("Agent One", "agent1@complaint.com", encoder.encode("agent123"), Role.AGENT));
        users.save(new User("Agent Two", "agent2@complaint.com", encoder.encode("agent123"), Role.AGENT));
        users.save(new User("Agent Three", "agent3@complaint.com", encoder.encode("agent123"), Role.AGENT));
        users.save(new User("Demo Customer", "customer@complaint.com", encoder.encode("cust123"), Role.CUSTOMER));
        
    }
}
