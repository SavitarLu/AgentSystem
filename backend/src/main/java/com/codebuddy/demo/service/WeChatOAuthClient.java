package com.codebuddy.demo.service;

public interface WeChatOAuthClient {

    WeChatAccessToken exchangeCode(String appId, String appSecret, String code);

    record WeChatAccessToken(
            String accessToken,
            String openId
    ) {
    }
}
