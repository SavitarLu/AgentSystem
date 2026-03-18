package com.codebuddy.demo.dto;

import java.util.List;

public record UserGroupResponse(
        Long id,
        String code,
        String name,
        String description,
        List<Long> userIds,
        List<String> usernames,
        List<Long> permissionIds,
        List<String> permissionCodes
) {
}
