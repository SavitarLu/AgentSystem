package com.codebuddy.demo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminModulesTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldManageGroupsPermissionsSettingsAndReports() throws Exception {
        String token = loginAndGetToken();

        MvcResult permissionResult = mockMvc.perform(post("/api/permissions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"REPORT_EXPORT\",\"name\":\"导出报表\",\"module\":\"报表分析\",\"description\":\"允许导出报表\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("REPORT_EXPORT"))
                .andReturn();

        long permissionId = objectMapper.readTree(permissionResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/groups")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"REPORTER\",\"name\":\"报表专员\",\"description\":\"负责报表分析\",\"userIds\":[1],\"permissionIds\": [" + permissionId + "]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("REPORTER"))
                .andExpect(jsonPath("$.permissionCodes[0]").value("REPORT_EXPORT"));

        mockMvc.perform(get("/api/dashboard/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stats.groupCount").isNumber())
                .andExpect(jsonPath("$.notices").isArray());

        mockMvc.perform(get("/api/settings")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].settingKey").exists());

        mockMvc.perform(put("/api/settings/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":\"智能执行系统测试环境\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.value").value("智能执行系统测试环境"));

        mockMvc.perform(get("/api/reports")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .param("module", "权限管理"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").isNumber())
                .andExpect(jsonPath("$.logs").isArray());
    }

    private String loginAndGetToken() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("token").asText();
    }
}
