package com.codebuddy.demo.dto;

import jakarta.validation.constraints.NotBlank;

public record WeChatTicketExchangeRequest(
        @NotBlank(message = "微信登录票据不能为空")
        String ticket
) {
}
