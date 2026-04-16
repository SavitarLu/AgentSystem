package com.codebuddy.demo.service;

import com.codebuddy.demo.exception.UnauthorizedException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

@Service
public class HttpWeChatOAuthClient implements WeChatOAuthClient {

    private final RestClient restClient;

    public HttpWeChatOAuthClient(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @Override
    public WeChatAccessToken exchangeCode(String appId, String appSecret, String code) {
        JsonNode response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .scheme("https")
                        .host("api.weixin.qq.com")
                        .path("/sns/oauth2/access_token")
                        .queryParam("appid", appId)
                        .queryParam("secret", appSecret)
                        .queryParam("code", code)
                        .queryParam("grant_type", "authorization_code")
                        .build())
                .retrieve()
                .body(JsonNode.class);

        if (response == null) {
            throw new UnauthorizedException("微信授权返回为空，请稍后重试");
        }

        if (response.has("errcode") && response.path("errcode").asInt() != 0) {
            throw new UnauthorizedException("微信授权失败: " + response.path("errmsg").asText("unknown error"));
        }

        String accessToken = trimToNull(response.path("access_token").asText(null));
        String openId = trimToNull(response.path("openid").asText(null));
        if (!StringUtils.hasText(accessToken) || !StringUtils.hasText(openId)) {
            throw new UnauthorizedException("微信授权未返回有效的 access_token 或 openid");
        }

        return new WeChatAccessToken(accessToken, openId);
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
