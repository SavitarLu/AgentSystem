package com.codebuddy.demo.security;

import com.codebuddy.demo.exception.UnauthorizedException;
import com.codebuddy.demo.model.UserAccount;
import com.codebuddy.demo.service.AuthService;
import com.codebuddy.demo.service.AuthorizationService;
import com.codebuddy.demo.service.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.method.HandlerMethod;

@Component
public class JwtAuthInterceptor implements HandlerInterceptor {

    private final JwtService jwtService;
    private final AuthService authService;
    private final AuthorizationService authorizationService;

    public JwtAuthInterceptor(JwtService jwtService,
                              AuthService authService,
                              AuthorizationService authorizationService) {
        this.jwtService = jwtService;
        this.authService = authService;
        this.authorizationService = authorizationService;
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

        if (handler instanceof HandlerMethod handlerMethod) {
            RequiredPermission requiredPermission = resolveRequiredPermission(handlerMethod);
            if (requiredPermission != null) {
                authorizationService.ensurePermission(user, requiredPermission.value());
            }
        }

        return true;
    }

    private RequiredPermission resolveRequiredPermission(HandlerMethod handlerMethod) {
        RequiredPermission methodPermission = AnnotatedElementUtils.findMergedAnnotation(
                handlerMethod.getMethod(),
                RequiredPermission.class
        );
        if (methodPermission != null) {
            return methodPermission;
        }
        return AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getBeanType(), RequiredPermission.class);
    }
}
