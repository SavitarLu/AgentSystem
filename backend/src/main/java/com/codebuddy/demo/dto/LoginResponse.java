package com.codebuddy.demo.dto;

public record LoginResponse(
        boolean success,
        String message,
        String token,
        UserProfileResponse user,
        String loginIp,
        String loginAt
) {
}
