package com.codebuddy.demo.controller;

import com.codebuddy.demo.dto.LoginRequest;
import com.codebuddy.demo.dto.LoginResponse;
import com.codebuddy.demo.dto.UserProfileResponse;
import com.codebuddy.demo.dto.WeChatAuthorizeUrlResponse;
import com.codebuddy.demo.dto.WeChatLoginStatusResponse;
import com.codebuddy.demo.dto.WeChatTicketExchangeRequest;
import com.codebuddy.demo.model.UserAccount;
import com.codebuddy.demo.service.AuditLogService;
import com.codebuddy.demo.service.AuthorizationService;
import com.codebuddy.demo.service.AuthService;
import com.codebuddy.demo.service.JwtService;
import com.codebuddy.demo.service.WeChatAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;
    private final AuthorizationService authorizationService;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;
    private final WeChatAuthService weChatAuthService;

    public AuthController(AuthService authService,
                          AuthorizationService authorizationService,
                          JwtService jwtService,
                          AuditLogService auditLogService,
                          WeChatAuthService weChatAuthService) {
        this.authService = authService;
        this.authorizationService = authorizationService;
        this.jwtService = jwtService;
        this.auditLogService = auditLogService;
        this.weChatAuthService = weChatAuthService;
    }

    @PostMapping({"/login", "/auth/login"})
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        UserAccount user = authService.authenticate(request);
        String token = jwtService.generateToken(user);
        String loginIp = resolveClientIp(servletRequest);
        String loginAt = LocalDateTime.now().toString();
        auditLogService.record("登录鉴权", "登录系统", user.getUsername(), "登录 IP: " + loginIp);
        return ResponseEntity.ok(new LoginResponse(true, "登录成功", token, authorizationService.buildUserProfile(user), loginIp, loginAt));
    }

    @GetMapping("/auth/me")
    public ResponseEntity<UserProfileResponse> currentUser(HttpServletRequest request) {
        UserAccount currentUser = (UserAccount) request.getAttribute("currentUser");
        return ResponseEntity.ok(authorizationService.buildUserProfile(currentUser));
    }

    @GetMapping("/auth/wechat/status")
    public ResponseEntity<WeChatLoginStatusResponse> weChatLoginStatus() {
        return ResponseEntity.ok(weChatAuthService.getLoginStatus());
    }

    @GetMapping("/auth/wechat/authorize-url")
    public ResponseEntity<WeChatAuthorizeUrlResponse> weChatAuthorizeUrl(@RequestParam(required = false) String redirect) {
        return ResponseEntity.ok(weChatAuthService.createAuthorizeUrl(redirect));
    }

    @GetMapping("/auth/wechat/callback")
    public ResponseEntity<Void> weChatCallback(@RequestParam(required = false) String code,
                                               @RequestParam(required = false) String state,
                                               HttpServletRequest servletRequest) {
        URI redirectUri = weChatAuthService.handleCallback(code, state, resolveClientIp(servletRequest));
        return ResponseEntity.status(HttpStatus.FOUND).location(redirectUri).build();
    }

    @PostMapping("/auth/wechat/exchange")
    public ResponseEntity<LoginResponse> exchangeWeChatTicket(@Valid @RequestBody WeChatTicketExchangeRequest request) {
        return ResponseEntity.ok(weChatAuthService.exchangeLoginTicket(request.ticket()));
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
