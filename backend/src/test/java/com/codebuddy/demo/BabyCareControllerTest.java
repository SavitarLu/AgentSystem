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

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BabyCareControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldCreateBabyCareRecordsAndBuildReport() throws Exception {
        String token = loginAndGetToken("admin", "123456");

        mockMvc.perform(put("/api/baby-care/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"birthDate\":\"2026-04-26\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.birthDate").value("2026-04-26"));

        mockMvc.perform(get("/api/baby-care/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.birthDate").value("2026-04-26"));

        MvcResult feedingResult = mockMvc.perform(post("/api/baby-care/records")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "FEEDING",
                                  "occurredAt": "2026-05-03T08:10:00",
                                  "amountMl": 90,
                                  "note": "早晨第一顿"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("FEEDING"))
                .andExpect(jsonPath("$.typeName").value("喝奶"))
                .andExpect(jsonPath("$.amountMl").value(90))
                .andReturn();

        JsonNode feedingBody = objectMapper.readTree(feedingResult.getResponse().getContentAsString());
        long feedingId = feedingBody.get("id").asLong();

        mockMvc.perform(post("/api/baby-care/records")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "STOOL",
                                  "occurredAt": "2026-05-03T09:20:00",
                                  "note": "颜色正常"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("STOOL"))
                .andExpect(jsonPath("$.typeName").value("便便"));

        mockMvc.perform(get("/api/baby-care/records")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .param("type", "FEEDING")
                        .param("startTime", "2026-05-03T00:00:00")
                        .param("endTime", "2026-05-03T23:59:59"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("FEEDING"));

        mockMvc.perform(get("/api/baby-care/report")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .param("startDate", "2026-05-03")
                        .param("endDate", "2026-05-03"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.feedingCount").value(1))
                .andExpect(jsonPath("$.summary.stoolCount").value(1))
                .andExpect(jsonPath("$.summary.totalAmountMl").value(90))
                .andExpect(jsonPath("$.days[0].date").value("2026-05-03"))
                .andExpect(jsonPath("$.days[0].ageInDays").value(8))
                .andExpect(jsonPath("$.days[0].ageLabel").value("第 8 天"))
                .andExpect(jsonPath("$.days[0].feedingCount").value(1))
                .andExpect(jsonPath("$.days[0].feedingReference.label").value("8-15天"))
                .andExpect(jsonPath("$.days[0].feedingReference.dailyTotalRange").value("400-500"))
                .andExpect(jsonPath("$.days[0].dailyTotalStatus").value("LOW"))
                .andExpect(jsonPath("$.days[0].dailyTotalDiffMl").value(-310))
                .andExpect(jsonPath("$.records[*].type").value(hasItem("STOOL")));

        mockMvc.perform(delete("/api/baby-care/records/{id}", feedingId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("token")
                .asText();
    }
}
