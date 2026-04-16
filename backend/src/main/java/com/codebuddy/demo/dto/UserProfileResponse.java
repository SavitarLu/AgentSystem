package com.codebuddy.demo.dto;

public record UserProfileResponse(
        Long id,
        String username,
        String displayName,
        java.util.List<String> groupCodes,
        java.util.List<String> permissionCodes
) {
}
