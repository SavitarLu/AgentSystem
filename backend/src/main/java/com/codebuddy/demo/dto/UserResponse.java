package com.codebuddy.demo.dto;

public record UserResponse(
        Long id,
        String username,
        String wechatOpenId
) {
}
