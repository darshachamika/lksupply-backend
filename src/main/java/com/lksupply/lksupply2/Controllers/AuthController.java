package com.lksupply.lksupply2.Controllers;

import com.lksupply.lksupply2.entity.User;
import com.lksupply.lksupply2.repository.UserRepository;
import com.lksupply.lksupply2.security.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired private UserRepository userRepo;
    @Autowired private JwtUtils jwtUtils;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @GetMapping("/csrf")
    public Map<String,String> csrf(org.springframework.security.web.csrf.CsrfToken token) {
        return Map.of("token", token.getToken(), "header", token.getHeaderName());
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(java.security.Principal principal) {
        if (principal == null) return ResponseEntity.status(401).build();
        User user = userRepo.findByUsername(principal.getName()).orElse(null);
        if (user == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(Map.of("name", user.getUsername(), "username", user.getUsername(), "role", user.getRole()));
    }

    private boolean valid(String password) {
        return password != null && password.length() >= 10 && password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String,String> data) {
        String name = data.get("username"), password = data.get("password");
        if (name == null || !name.matches("[A-Za-z0-9._-]{3,32}") || !valid(password))
            return ResponseEntity.badRequest().body("Invalid username or password format");
        User user = new User();
        user.setUsername(name);
        user.setRole("PUBLIC");
        user.setPassword(encoder.encode(password));
        try {
            userRepo.saveAndFlush(user);
        } catch (org.springframework.dao.DataIntegrityViolationException conflict) {
            return ResponseEntity.status(409).body("Username unavailable");
        }
        return ResponseEntity.status(201).build();
    }

    @PutMapping("/password")
    public ResponseEntity<?> changePassword(@RequestBody Map<String, String> request) {
        java.security.Principal principal = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (principal == null || !valid(request.get("newPassword")) || request.get("oldPassword") == null) return ResponseEntity.badRequest().build();
        String username = principal.getName();
        String oldPwd = request.get("oldPassword");
        String newPwd = request.get("newPassword");

        User user = userRepo.findByUsername(username).orElse(null);

        if (user == null) {
            return ResponseEntity.status(404).body("User not found");
        }

        // 1. Check if old password matches
        if (!encoder.matches(oldPwd, user.getPassword())) {
            return ResponseEntity.status(401).body("Incorrect old password");
        }

        // 2. Encrypt and Save new password
        user.setPassword(encoder.encode(newPwd));
        userRepo.save(user);

        return ResponseEntity.ok("Password updated successfully!");
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> data) {
        if (data.get("username") == null || data.get("password") == null || data.get("password").getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) return ResponseEntity.status(401).build();
        User user = userRepo.findByUsername(data.get("username")).orElse(null);
        if (user != null && encoder.matches(data.get("password"), user.getPassword())) {
            ResponseCookie jwtCookie = jwtUtils.generateJwtCookie(user.getUsername(), user.getRole());
            return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, jwtCookie.toString())
                    .body(Map.of("message", "Login Success", "role", user.getRole(), "name", user.getUsername()));
        }
        return ResponseEntity.status(401).body("Invalid Credentials");
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout() {
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, jwtUtils.getCleanJwtCookie().toString()).body("Logged out");
    }
}