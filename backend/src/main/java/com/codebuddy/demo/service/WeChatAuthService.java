package com.codebuddy.demo.service;

import com.codebuddy.demo.config.WeChatMpProperties;
import com.codebuddy.demo.dto.LoginResponse;
import com.codebuddy.demo.dto.WeChatAuthorizeUrlResponse;
import com.codebuddy.demo.dto.WeChatLoginStatusResponse;
import com.codebuddy.demo.exception.ResourceNotFoundException;
import com.codebuddy.demo.exception.UnauthorizedException;
import com.codebuddy.demo.model.SystemSetting;
import com.codebuddy.demo.model.UserAccount;
import com.codebuddy.demo.model.UserGroup;
import com.codebuddy.demo.repository.SystemSettingRepository;
import com.codebuddy.demo.repository.UserAccountRepository;
import com.codebuddy.demo.repository.UserGroupRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class WeChatAuthService {

    private static final Duration AUTHORIZATION_STATE_TTL = Duration.ofMinutes(10);
    private static final Duration LOGIN_TICKET_TTL = Duration.ofMinutes(2);
    private static final String DEFAULT_REDIRECT_PATH = "/welcome";
    private static final String WECHAT_AUTHORIZE_URL = "https://open.weixin.qq.com/connect/oauth2/authorize";
    private static final String SETTING_ENABLED = "wechat_mp_enabled";
    private static final String SETTING_APP_ID = "wechat_mp_app_id";
    private static final String SETTING_APP_SECRET = "wechat_mp_app_secret";
    private static final String SETTING_REDIRECT_URI = "wechat_mp_redirect_uri";
    private static final String SETTING_FRONTEND_LOGIN_URL = "wechat_mp_frontend_login_url";
    private static final String SETTING_SCOPE = "wechat_mp_scope";
    private static final String SETTING_AUTO_CREATE_USER = "wechat_mp_auto_create_user";
    private static final String SETTING_DEFAULT_GROUP_CODE = "wechat_mp_default_group_code";

    private final UserAccountRepository userAccountRepository;
    private final UserGroupRepository userGroupRepository;
    private final SystemSettingRepository systemSettingRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthorizationService authorizationService;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;
    private final WeChatOAuthClient weChatOAuthClient;
    private final WeChatMpProperties weChatMpProperties;
    private final ConcurrentMap<String, AuthorizationState> authorizationStates = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, LoginTicketEntry> loginTickets = new ConcurrentHashMap<>();

    public WeChatAuthService(UserAccountRepository userAccountRepository,
                             UserGroupRepository userGroupRepository,
                             SystemSettingRepository systemSettingRepository,
                             PasswordEncoder passwordEncoder,
                             AuthorizationService authorizationService,
                             JwtService jwtService,
                             AuditLogService auditLogService,
                             WeChatOAuthClient weChatOAuthClient,
                             WeChatMpProperties weChatMpProperties) {
        this.userAccountRepository = userAccountRepository;
        this.userGroupRepository = userGroupRepository;
        this.systemSettingRepository = systemSettingRepository;
        this.passwordEncoder = passwordEncoder;
        this.authorizationService = authorizationService;
        this.jwtService = jwtService;
        this.auditLogService = auditLogService;
        this.weChatOAuthClient = weChatOAuthClient;
        this.weChatMpProperties = weChatMpProperties;
    }

    @Transactional(readOnly = true)
    public WeChatLoginStatusResponse getLoginStatus() {
        return new WeChatLoginStatusResponse(loadSettings().ready());
    }

    @Transactional(readOnly = true)
    public WeChatAuthorizeUrlResponse createAuthorizeUrl(String redirectPath) {
        cleanupExpiredEntries();
        WeChatMpSettings settings = requireReadySettings();
        String state = UUID.randomUUID().toString();
        authorizationStates.put(state, new AuthorizationState(normalizeRedirectPath(redirectPath), Instant.now()));

        String authorizeUrl = UriComponentsBuilder.fromUriString(WECHAT_AUTHORIZE_URL)
                .queryParam("appid", settings.appId())
                .queryParam("redirect_uri", settings.redirectUri())
                .queryParam("response_type", "code")
                .queryParam("scope", settings.scope())
                .queryParam("state", state)
                .fragment("wechat_redirect")
                .build()
                .encode()
                .toUriString();

        return new WeChatAuthorizeUrlResponse(authorizeUrl);
    }

    @Transactional
    public URI handleCallback(String code, String state, String loginIp) {
        cleanupExpiredEntries();
        WeChatMpSettings settings = requireReadySettings();
        String redirectPath = DEFAULT_REDIRECT_PATH;

        try {
            AuthorizationState authorizationState = consumeAuthorizationState(state);
            redirectPath = authorizationState.redirectPath();

            if (!StringUtils.hasText(code)) {
                throw new UnauthorizedException("微信授权缺少 code，请重新发起登录");
            }

            WeChatOAuthClient.WeChatAccessToken accessToken = weChatOAuthClient.exchangeCode(
                    settings.appId(),
                    settings.appSecret(),
                    code.trim()
            );
            UserAccount user = resolveUser(accessToken, settings);
            LoginResponse loginResponse = buildLoginResponse(user, loginIp, "微信授权登录");
            String ticket = createLoginTicket(loginResponse);
            return buildFrontendRedirect(settings.frontendLoginUrl(), redirectPath, ticket, null);
        } catch (RuntimeException ex) {
            return buildFrontendRedirect(settings.frontendLoginUrl(), redirectPath, null, ex.getMessage());
        }
    }

    public LoginResponse exchangeLoginTicket(String ticket) {
        cleanupExpiredEntries();
        if (!StringUtils.hasText(ticket)) {
            throw new UnauthorizedException("微信登录票据无效，请重新发起授权");
        }

        LoginTicketEntry ticketEntry = loginTickets.remove(ticket.trim());
        if (ticketEntry == null || isExpired(ticketEntry.createdAt(), LOGIN_TICKET_TTL)) {
            throw new UnauthorizedException("微信登录票据已失效，请重新发起授权");
        }

        return ticketEntry.response();
    }

    private UserAccount resolveUser(WeChatOAuthClient.WeChatAccessToken accessToken, WeChatMpSettings settings) {
        String openId = trimToNull(accessToken.openId());
        if (!StringUtils.hasText(openId)) {
            throw new UnauthorizedException("微信授权未返回 OpenID");
        }

        return userAccountRepository.findByWechatOpenId(openId)
                .orElseGet(() -> createUserFromWeChat(openId, settings));
    }

    private UserAccount createUserFromWeChat(String openId, WeChatMpSettings settings) {
        if (!settings.autoCreateUser()) {
            throw new UnauthorizedException("当前微信未绑定系统账号，请联系管理员绑定当前微信 OpenID: " + openId);
        }

        UserAccount user = new UserAccount();
        user.setUsername(generateWeChatUsername(openId));
        user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setWechatOpenId(openId);
        UserAccount saved = userAccountRepository.save(user);
        bindDefaultGroup(saved, settings.defaultGroupCode());
        auditLogService.record("登录鉴权", "微信首次登录", saved.getUsername(), "通过微信公众号授权自动创建账号");
        return saved;
    }

    private void bindDefaultGroup(UserAccount user, String defaultGroupCode) {
        if (!StringUtils.hasText(defaultGroupCode)) {
            return;
        }

        UserGroup group = userGroupRepository.findByCode(defaultGroupCode.trim())
                .orElseThrow(() -> new ResourceNotFoundException("微信登录默认用户组不存在: " + defaultGroupCode));
        group.getUsers().add(user);
        userGroupRepository.save(group);
    }

    private LoginResponse buildLoginResponse(UserAccount user, String loginIp, String loginAction) {
        String token = jwtService.generateToken(user);
        String resolvedIp = StringUtils.hasText(loginIp) ? loginIp.trim() : "unknown";
        String loginAt = LocalDateTime.now().toString();
        auditLogService.record("登录鉴权", loginAction, user.getUsername(), "登录 IP: " + resolvedIp);
        return new LoginResponse(true, "登录成功", token, authorizationService.buildUserProfile(user), resolvedIp, loginAt);
    }

    private String createLoginTicket(LoginResponse loginResponse) {
        String ticket = UUID.randomUUID().toString();
        loginTickets.put(ticket, new LoginTicketEntry(loginResponse, Instant.now()));
        return ticket;
    }

    private AuthorizationState consumeAuthorizationState(String state) {
        if (!StringUtils.hasText(state)) {
            throw new UnauthorizedException("微信登录状态已失效，请重新发起授权");
        }

        AuthorizationState authorizationState = authorizationStates.remove(state.trim());
        if (authorizationState == null || isExpired(authorizationState.createdAt(), AUTHORIZATION_STATE_TTL)) {
            throw new UnauthorizedException("微信登录状态已失效，请重新发起授权");
        }

        return authorizationState;
    }

    private URI buildFrontendRedirect(String frontendLoginUrl, String redirectPath, String ticket, String errorMessage) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(frontendLoginUrl)
                .queryParam("redirect", normalizeRedirectPath(redirectPath));

        if (StringUtils.hasText(ticket)) {
            builder.queryParam("wechatTicket", ticket);
        }
        if (StringUtils.hasText(errorMessage)) {
            builder.queryParam("wechatError", errorMessage);
        }

        return builder.build().encode().toUri();
    }

    private WeChatMpSettings requireReadySettings() {
        WeChatMpSettings settings = loadSettings();
        if (!settings.ready()) {
            throw new UnauthorizedException("微信登录未启用或配置不完整，请联系管理员完成配置");
        }
        return settings;
    }

    private WeChatMpSettings loadSettings() {
        String appId = resolveSettingValue(SETTING_APP_ID, weChatMpProperties.getAppId());
        String appSecret = resolveSettingValue(SETTING_APP_SECRET, weChatMpProperties.getAppSecret());
        String redirectUri = resolveSettingValue(SETTING_REDIRECT_URI, weChatMpProperties.getRedirectUri());
        String frontendLoginUrl = resolveSettingValue(SETTING_FRONTEND_LOGIN_URL, weChatMpProperties.getFrontendLoginUrl());
        String scope = normalizeScope(resolveSettingValue(SETTING_SCOPE, weChatMpProperties.getScope()));
        String defaultGroupCode = resolveSettingValue(SETTING_DEFAULT_GROUP_CODE, weChatMpProperties.getDefaultGroupCode());
        boolean enabled = resolveBooleanSetting(SETTING_ENABLED, weChatMpProperties.isEnabled());
        boolean autoCreateUser = resolveBooleanSetting(SETTING_AUTO_CREATE_USER, weChatMpProperties.isAutoCreateUser());
        boolean ready = enabled
                && StringUtils.hasText(appId)
                && StringUtils.hasText(appSecret)
                && StringUtils.hasText(redirectUri)
                && StringUtils.hasText(frontendLoginUrl);

        return new WeChatMpSettings(
                enabled,
                ready,
                appId,
                appSecret,
                redirectUri,
                frontendLoginUrl,
                scope,
                autoCreateUser,
                defaultGroupCode
        );
    }

    private String resolveSettingValue(String key, String fallbackValue) {
        return systemSettingRepository.findBySettingKey(key)
                .map(SystemSetting::getValue)
                .map(this::trimToNull)
                .filter(StringUtils::hasText)
                .orElseGet(() -> trimToNull(fallbackValue));
    }

    private boolean resolveBooleanSetting(String key, boolean fallbackValue) {
        return systemSettingRepository.findBySettingKey(key)
                .map(SystemSetting::getValue)
                .map(this::trimToNull)
                .filter(StringUtils::hasText)
                .map(Boolean::parseBoolean)
                .orElse(fallbackValue);
    }

    private String normalizeScope(String scope) {
        if ("snsapi_userinfo".equalsIgnoreCase(scope)) {
            return "snsapi_userinfo";
        }
        return "snsapi_base";
    }

    private String normalizeRedirectPath(String redirectPath) {
        if (!StringUtils.hasText(redirectPath)) {
            return DEFAULT_REDIRECT_PATH;
        }

        String value = redirectPath.trim();
        if (!value.startsWith("/") || value.startsWith("//")) {
            return DEFAULT_REDIRECT_PATH;
        }
        return value;
    }

    private String generateWeChatUsername(String openId) {
        String candidate = "wx_" + openId.trim();
        if (candidate.length() > 50) {
            candidate = candidate.substring(candidate.length() - 50);
        }
        if (!userAccountRepository.existsByUsername(candidate)) {
            return candidate;
        }

        int sequence = 1;
        while (true) {
            String suffix = "_" + sequence;
            int maxPrefixLength = 50 - suffix.length();
            String prefix = candidate.length() > maxPrefixLength ? candidate.substring(0, maxPrefixLength) : candidate;
            String attempt = prefix + suffix;
            if (!userAccountRepository.existsByUsername(attempt)) {
                return attempt;
            }
            sequence++;
        }
    }

    private void cleanupExpiredEntries() {
        Instant now = Instant.now();
        authorizationStates.entrySet().removeIf(entry -> entry.getValue().createdAt().plus(AUTHORIZATION_STATE_TTL).isBefore(now));
        loginTickets.entrySet().removeIf(entry -> entry.getValue().createdAt().plus(LOGIN_TICKET_TTL).isBefore(now));
    }

    private boolean isExpired(Instant createdAt, Duration ttl) {
        return createdAt.plus(ttl).isBefore(Instant.now());
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private record AuthorizationState(
            String redirectPath,
            Instant createdAt
    ) {
    }

    private record LoginTicketEntry(
            LoginResponse response,
            Instant createdAt
    ) {
    }

    private record WeChatMpSettings(
            boolean enabled,
            boolean ready,
            String appId,
            String appSecret,
            String redirectUri,
            String frontendLoginUrl,
            String scope,
            boolean autoCreateUser,
            String defaultGroupCode
    ) {
    }
}
