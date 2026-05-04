package com.codebuddy.demo;

import com.codebuddy.demo.model.PermissionItem;
import com.codebuddy.demo.model.UserAccount;
import com.codebuddy.demo.model.UserGroup;
import com.codebuddy.demo.repository.PermissionItemRepository;
import com.codebuddy.demo.repository.UserAccountRepository;
import com.codebuddy.demo.repository.UserGroupRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AccessControlTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private UserGroupRepository userGroupRepository;

    @Autowired
    private PermissionItemRepository permissionItemRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void shouldBlockEndpointsWhenUserLacksPermission() throws Exception {
        PermissionItem reportView = permissionItemRepository.findByCode("REPORT_VIEW")
                .orElseThrow();

        UserAccount reporter = new UserAccount();
        reporter.setUsername("reporter01");
        reporter.setPassword(passwordEncoder.encode("12345678"));
        UserAccount savedUser = userAccountRepository.save(reporter);

        UserGroup reportGroup = new UserGroup();
        reportGroup.setCode("REPORT_ONLY");
        reportGroup.setName("报表只读组");
        reportGroup.setDescription("仅允许查看报表");
        reportGroup.setUsers(new LinkedHashSet<>(java.util.List.of(savedUser)));
        reportGroup.setPermissions(new LinkedHashSet<>(java.util.List.of(reportView)));
        userGroupRepository.save(reportGroup);

        String token = loginAndGetToken("reporter01", "12345678");

        mockMvc.perform(get("/api/reports")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("当前账号缺少权限: USER_MANAGE"));

        mockMvc.perform(get("/api/baby-care/report")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("当前账号缺少权限: BABY_CARE_MANAGE"));
    }

    @Test
    void shouldRejectUnknownIdsWhenCreatingGroup() throws Exception {
        String token = loginAndGetToken("admin", "123456");

        mockMvc.perform(post("/api/groups")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"BROKEN_GROUP\",\"name\":\"无效绑定组\",\"description\":\"测试非法绑定\",\"userIds\":[9999],\"permissionIds\":[8888]}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("以下用户不存在: 9999"));
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();

        return new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(result.getResponse().getContentAsString())
                .get("token")
                .asText();
    }
}
