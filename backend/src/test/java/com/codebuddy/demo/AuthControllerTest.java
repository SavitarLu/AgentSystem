package com.codebuddy.demo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import com.codebuddy.demo.model.SystemSetting;
import com.codebuddy.demo.model.UserAccount;
import com.codebuddy.demo.repository.SystemSettingRepository;
import com.codebuddy.demo.repository.UserAccountRepository;
import com.codebuddy.demo.service.WeChatOAuthClient;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private SystemSettingRepository systemSettingRepository;

    @MockBean
    private WeChatOAuthClient weChatOAuthClient;

    @Test
    void shouldLoginAndReadCurrentUser() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.user.username").value("admin"))
                .andExpect(jsonPath("$.user.groupCodes").value(hasItem("ADMIN")))
                .andExpect(jsonPath("$.user.permissionCodes").value(hasItem("USER_MANAGE")))
                .andReturn();

        JsonNode loginBody = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = loginBody.get("token").asText();

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.displayName").value("admin"))
                .andExpect(jsonPath("$.groupCodes").value(hasItem("ADMIN")))
                .andExpect(jsonPath("$.permissionCodes").value(hasItem("REPORT_VIEW")));
    }

    @Test
    void shouldLoginByWeChatWhenOpenIdBound() throws Exception {
        configureWeChatSettings("true", "test-app-id", "test-app-secret", "https://backend.example.com/api/auth/wechat/callback",
                "http://localhost:5173/login", "snsapi_base", "", "");

        UserAccount admin = userAccountRepository.findByUsername("admin").orElseThrow();
        admin.setWechatOpenId("openid-admin");
        userAccountRepository.save(admin);

        when(weChatOAuthClient.exchangeCode("test-app-id", "test-app-secret", "wechat-code"))
                .thenReturn(new WeChatOAuthClient.WeChatAccessToken("access-token", "openid-admin"));

        mockMvc.perform(get("/api/auth/wechat/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true));

        MvcResult authorizeResult = mockMvc.perform(get("/api/auth/wechat/authorize-url")
                        .param("redirect", "/reports"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode authorizeBody = objectMapper.readTree(authorizeResult.getResponse().getContentAsString());
        String authorizeUrl = authorizeBody.get("authorizeUrl").asText();
        String state = UriComponentsBuilder.fromUriString(authorizeUrl).build().getQueryParams().getFirst("state");

        MvcResult callbackResult = mockMvc.perform(get("/api/auth/wechat/callback")
                        .param("code", "wechat-code")
                        .param("state", state))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        String frontendRedirectUrl = callbackResult.getResponse().getRedirectedUrl();
        String ticket = UriComponentsBuilder.fromUriString(frontendRedirectUrl).build().getQueryParams().getFirst("wechatTicket");

        mockMvc.perform(post("/api/auth/wechat/exchange")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ticket\":\"" + ticket + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.user.username").value("admin"))
                .andExpect(jsonPath("$.user.groupCodes").value(hasItem("ADMIN")));
    }

    @Test
    void shouldAutoCreateUserByWeChatWhenEnabled() throws Exception {
        configureWeChatSettings("true", "test-app-id", "test-app-secret", "https://backend.example.com/api/auth/wechat/callback",
                "http://localhost:5173/login", "snsapi_base", "true", "ADMIN");

        when(weChatOAuthClient.exchangeCode("test-app-id", "test-app-secret", "new-user-code"))
                .thenReturn(new WeChatOAuthClient.WeChatAccessToken("access-token", "openid-new-user"));

        MvcResult authorizeResult = mockMvc.perform(get("/api/auth/wechat/authorize-url")
                        .param("redirect", "/welcome"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode authorizeBody = objectMapper.readTree(authorizeResult.getResponse().getContentAsString());
        String authorizeUrl = authorizeBody.get("authorizeUrl").asText();
        String state = UriComponentsBuilder.fromUriString(authorizeUrl).build().getQueryParams().getFirst("state");

        MvcResult callbackResult = mockMvc.perform(get("/api/auth/wechat/callback")
                        .param("code", "new-user-code")
                        .param("state", state))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        String frontendRedirectUrl = callbackResult.getResponse().getRedirectedUrl();
        String ticket = UriComponentsBuilder.fromUriString(frontendRedirectUrl).build().getQueryParams().getFirst("wechatTicket");

        mockMvc.perform(post("/api/auth/wechat/exchange")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ticket\":\"" + ticket + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.user.username").value(startsWith("wx_")))
                .andExpect(jsonPath("$.user.groupCodes").value(hasItem("ADMIN")));
    }

    private void configureWeChatSettings(String enabled,
                                         String appId,
                                         String appSecret,
                                         String redirectUri,
                                         String frontendLoginUrl,
                                         String scope,
                                         String autoCreateUser,
                                         String defaultGroupCode) {
        updateSetting("wechat_mp_enabled", enabled);
        updateSetting("wechat_mp_app_id", appId);
        updateSetting("wechat_mp_app_secret", appSecret);
        updateSetting("wechat_mp_redirect_uri", redirectUri);
        updateSetting("wechat_mp_frontend_login_url", frontendLoginUrl);
        updateSetting("wechat_mp_scope", scope);
        updateSetting("wechat_mp_auto_create_user", autoCreateUser);
        updateSetting("wechat_mp_default_group_code", defaultGroupCode);
    }

    private void updateSetting(String key, String value) {
        SystemSetting setting = systemSettingRepository.findBySettingKey(key).orElseThrow();
        setting.setValue(value);
        systemSettingRepository.save(setting);
    }
}
