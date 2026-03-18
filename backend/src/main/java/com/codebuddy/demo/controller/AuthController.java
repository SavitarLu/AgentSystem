package com.codebuddy.demo.controller;

import com.codebuddy.demo.dto.LoginRequest;
import com.codebuddy.demo.dto.LoginResponse;
import com.codebuddy.demo.dto.UserProfileResponse;
import com.codebuddy.demo.model.UserAccount;
import com.codebuddy.demo.service.AuditLogService;
import com.codebuddy.demo.service.AuthService;
import com.codebuddy.demo.service.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;

    public AuthController(AuthService authService, JwtService jwtService, AuditLogService auditLogService) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.auditLogService = auditLogService;
    }

    @PostMapping({"/login", "/auth/login"})
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        UserAccount user = authService.authenticate(request);
        String token = jwtService.generateToken(user);
        String loginIp = resolveClientIp(servletRequest);
        String loginAt = LocalDateTime.now().toString();
        auditLogService.record("登录鉴权", "登录系统", user.getUsername(), "登录 IP: " + loginIp);
        return ResponseEntity.ok(new LoginResponse(true, "登录成功", token, toUserProfile(user), loginIp, loginAt));
    }

    @GetMapping("/auth/me")
    public ResponseEntity<UserProfileResponse> currentUser(HttpServletRequest request) {
        UserAccount currentUser = (UserAccount) request.getAttribute("currentUser");
        return ResponseEntity.ok(toUserProfile(currentUser));
    }

    private UserProfileResponse toUserProfile(UserAccount user) {
        return new UserProfileResponse(user.getId(), user.getUsername(), user.getUsername());
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }

        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }

        return request.getRemoteAddr();
    }
}
