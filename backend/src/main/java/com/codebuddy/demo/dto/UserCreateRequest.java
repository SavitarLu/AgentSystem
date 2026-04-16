package com.codebuddy.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(
        @NotBlank(message = "用户名不能为空")
        @Size(max = 50, message = "用户名长度不能超过50")
        String username,
        @NotBlank(message = "密码不能为空")
        @Size(min = 6, max = 100, message = "密码长度需在6到100之间")
        String password,
        @Size(max = 128, message = "微信 OpenID 长度不能超过128")
        String wechatOpenId
) {
}
