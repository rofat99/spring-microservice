package com.micro.apigateway.controller;

import com.micro.apigateway.dto.LoginRequest;
import com.micro.apigateway.dto.LoginResponse;
import com.micro.apigateway.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final JwtUtil jwtUtil;

    // Simple in-memory user store (in production, use a database)
    private static final Map<String, String> USERS = new HashMap<>();
    private static final Map<String, List<String>> USER_ROLES = new HashMap<>();

    static {
        USERS.put("admin", "admin123");
        USERS.put("user", "user123");
        USER_ROLES.put("admin", Arrays.asList("ADMIN", "USER"));
        USER_ROLES.put("user", Arrays.asList("USER"));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        log.info("Login attempt for user: {}", request.getUsername());
        
        String password = USERS.get(request.getUsername());
        if (password == null || !password.equals(request.getPassword())) {
            log.warn("Invalid login attempt for user: {}", request.getUsername());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new LoginResponse(null, "Invalid credentials", false));
        }

        List<String> roles = USER_ROLES.getOrDefault(request.getUsername(), Arrays.asList("USER"));
        String token = jwtUtil.generateToken(request.getUsername(), roles);

        log.info("Successful login for user: {}", request.getUsername());
        return ResponseEntity.ok(new LoginResponse(token, "Login successful", true));
    }

    @PostMapping("/validate")
    public ResponseEntity<Map<String, Object>> validateToken(@RequestHeader("Authorization") String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("valid", false, "message", "Invalid authorization header"));
        }

        String token = authHeader.substring(7);
        boolean isValid = jwtUtil.validateToken(token);

        Map<String, Object> response = new HashMap<>();
        response.put("valid", isValid);
        if (isValid) {
            response.put("username", jwtUtil.getUsernameFromToken(token));
            response.put("roles", jwtUtil.getRolesFromToken(token));
        } else {
            response.put("message", "Token is invalid or expired");
        }

        return ResponseEntity.ok(response);
    }
}

