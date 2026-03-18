package com.codebuddy.demo.security;

import com.codebuddy.demo.exception.UnauthorizedException;
import com.codebuddy.demo.model.UserAccount;
import com.codebuddy.demo.service.AuthService;
import com.codebuddy.demo.service.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class JwtAuthInterceptor implements HandlerInterceptor {

    private final JwtService jwtService;
    private final AuthService authService;

    public JwtAuthInterceptor(JwtService jwtService, AuthService authService) {
        this.jwtService = jwtService;
        this.authService = authService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new UnauthorizedException("未登录或令牌缺失");
        }

        String token = authorization.substring(7);
        String username = jwtService.extractUsername(token);
        UserAccount user = authService.getUserByUsername(username);
        request.setAttribute("currentUser", user);
        return true;
    }
}
