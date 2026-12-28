package com.kaoyan;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import com.kaoyan.user.User;
import com.kaoyan.user.UserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.data.seed-schools=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SchoolProgramIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserMapper userMapper;

    @Test
    void seededProgramsCanBeListedFilteredAndViewed() throws Exception {
        String token = registerAndGetToken("programlist");

        mockMvc.perform(get("/api/programs").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.total").value(12))
                .andExpect(jsonPath("$.data.items.length()").value(6))
                .andExpect(jsonPath("$.data.totalPages").value(2));

        mockMvc.perform(get("/api/programs")
                        .param("keyword", "北京邮电")
                        .param("province", "北京")
                        .param("degreeType", "学硕")
                        .param("subject", "408")
                        .param("year", "2026")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].schoolName").value("北京邮电大学"))
                .andExpect(jsonPath("$.data.items[0].majorCode").value("081200"))
                .andExpect(jsonPath("$.data.items[0].admissionMinScore").value(348))
                .andExpect(jsonPath("$.data.items[0].recommendedExemptCount").value(nullValue()));

        mockMvc.perform(get("/api/programs/filters").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.schoolCount").value(8))
                .andExpect(jsonPath("$.data.programCount").value(12))
                .andExpect(jsonPath("$.data.provinces", hasItems("北京", "四川", "云南")))
                .andExpect(jsonPath("$.data.years", hasItems(2023, 2024, 2025, 2026)));

        mockMvc.perform(get("/api/programs/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.school.name").value("北京邮电大学"))
                .andExpect(jsonPath("$.data.majorCode").value("081200"))
                .andExpect(jsonPath("$.data.stats.length()").value(4))
                .andExpect(jsonPath("$.data.stats[0].year").value(2023))
                .andExpect(jsonPath("$.data.stats[3].recommendedExemptCount").value(nullValue()))
                .andExpect(jsonPath("$.data.sourceName").value("项目演示数据（非官方）"));
    }

    @Test
    void favoritesAndCompareWorkForStudent() throws Exception {
        String token = registerAndGetToken("programfav");

        mockMvc.perform(post("/api/programs/1/favorite").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true));

        mockMvc.perform(get("/api/favorites").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(1))
                .andExpect(jsonPath("$.data[0].favorite").value(true));

        mockMvc.perform(get("/api/programs/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.favorite").value(true));

        mockMvc.perform(get("/api/programs/compare").param("ids", "1,2")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].school.name").value("北京邮电大学"))
                .andExpect(jsonPath("$.data[1].majorName").value("人工智能"));

        mockMvc.perform(get("/api/programs/compare").param("ids", "1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("请选择 2–4 个院校专业进行对比"));

        mockMvc.perform(delete("/api/programs/1/favorite").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(false));

        mockMvc.perform(get("/api/favorites").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void adminCanUpdateProgramAndFavoritingStudentGetsNotified() throws Exception {
        String studentToken = registerAndGetToken("notice");
        mockMvc.perform(post("/api/programs/1/favorite").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());

        String adminName = registerUser("adminprogram").username();
        User admin = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, adminName)
        );
        admin.setRole("ADMIN");
        userMapper.updateById(admin);

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(adminName, "123456")))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = JsonPath.read(
                loginResult.getResponse().getContentAsString(StandardCharsets.UTF_8),
                "$.data.token"
        );

        Map<String, Object> update = new LinkedHashMap<>();
        update.put("campus", "沙河校区");
        update.put("examSubjects", List.of("101思想政治理论", "201英语（一）", "301数学（一）", "408计算机学科专业基础"));
        update.put("referenceBooks", List.of("《数据结构》演示参考书", "《计算机网络》演示参考书"));
        mockMvc.perform(put("/api/admin/programs/1")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.campus").value("沙河校区"))
                .andExpect(jsonPath("$.data.referenceBooks[0]").value("《数据结构》演示参考书"));

        MvcResult notificationsResult = mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].programId").value(1))
                .andExpect(jsonPath("$.data[0].read").value(false))
                .andReturn();
        Number notificationId = JsonPath.read(
                notificationsResult.getResponse().getContentAsString(StandardCharsets.UTF_8),
                "$.data[0].id"
        );

        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count").value(1));

        mockMvc.perform(post("/api/notifications/{id}/read", notificationId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count").value(0));

        Map<String, Object> stat = new LinkedHashMap<>();
        stat.put("year", 2027);
        stat.put("enrollmentCount", 130);
        stat.put("recommendedExemptCount", 70);
        stat.put("reexamLine", 335);
        stat.put("admissionMinScore", 345);
        stat.put("admissionAvgScore", 368.5);
        stat.put("applicationAdmitRatio", 9.8);
        stat.put("sourceName", "管理员维护演示");
        stat.put("note", "集成测试数据");
        mockMvc.perform(put("/api/admin/programs/1/stats")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(stat)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stats.length()").value(5))
                .andExpect(jsonPath("$.data.stats[4].year").value(2027))
                .andExpect(jsonPath("$.data.stats[4].reexamLine").value(335));

        mockMvc.perform(get("/api/notifications").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].read").value(false));

        mockMvc.perform(post("/api/notifications/read-all")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count").value(0));
    }

    @Test
    void studentCannotUseAdminProgramMaintenance() throws Exception {
        String token = registerAndGetToken("notadmin");
        mockMvc.perform(put("/api/admin/programs/1")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"campus\":\"不允许修改\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("仅平台管理员可以维护院校数据"));
    }

    private TestUser registerUser(String prefix) throws Exception {
        String shortPrefix = prefix.substring(0, Math.min(prefix.length(), 7));
        String username = shortPrefix + Long.toString(System.nanoTime(), 36);
        String body = objectMapper.writeValueAsString(Map.of(
                "username", username,
                "password", "123456",
                "nickname", "测试同学"
        ));
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        String token = JsonPath.read(
                result.getResponse().getContentAsString(StandardCharsets.UTF_8),
                "$.data.token"
        );
        return new TestUser(username, token);
    }

    private String registerAndGetToken(String prefix) throws Exception {
        return registerUser(prefix).token();
    }

    private String loginBody(String username, String password) throws Exception {
        return objectMapper.writeValueAsString(Map.of("username", username, "password", password));
    }

    private record TestUser(String username, String token) {
    }
}
