package com.codebuddy.demo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.wechat.mp")
public class WeChatMpProperties {

    private boolean enabled;
    private String appId = "";
    private String appSecret = "";
    private String redirectUri = "";
    private String frontendLoginUrl = "";
    private String scope = "snsapi_base";
    private boolean autoCreateUser;
    private String defaultGroupCode = "";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getAppId() {
        return appId;
    }

    public void setAppId(String appId) {
        this.appId = appId;
    }

    public String getAppSecret() {
        return appSecret;
    }

    public void setAppSecret(String appSecret) {
        this.appSecret = appSecret;
    }

    public String getRedirectUri() {
        return redirectUri;
    }

    public void setRedirectUri(String redirectUri) {
        this.redirectUri = redirectUri;
    }

    public String getFrontendLoginUrl() {
        return frontendLoginUrl;
    }

    public void setFrontendLoginUrl(String frontendLoginUrl) {
        this.frontendLoginUrl = frontendLoginUrl;
    }

    public String getScope() {
        return scope;
    }

    public void setScope(String scope) {
        this.scope = scope;
    }

    public boolean isAutoCreateUser() {
        return autoCreateUser;
    }

    public void setAutoCreateUser(boolean autoCreateUser) {
        this.autoCreateUser = autoCreateUser;
    }

    public String getDefaultGroupCode() {
        return defaultGroupCode;
    }

    public void setDefaultGroupCode(String defaultGroupCode) {
        this.defaultGroupCode = defaultGroupCode;
    }
}
