package com.codebuddy.demo.dto;

public record UserProfileResponse(
        Long id,
        String username,
        String displayName
) {
}
