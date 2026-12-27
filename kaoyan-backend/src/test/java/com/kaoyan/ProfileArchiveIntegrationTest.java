package com.kaoyan;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfileArchiveIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void profileNicknamePasswordAndAvatar() throws Exception {
        TestUser testUser = registerUser("profile");
        String token = testUser.token();

        mockMvc.perform(get("/api/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.username").isNotEmpty());

        mockMvc.perform(put("/api/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("nickname", "新昵称"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value("新昵称"));

        mockMvc.perform(put("/api/profile/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(passwordBody("123456", "654321")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(testUser.username(), "wrong-password")))
                .andExpect(status().isUnauthorized());

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(testUser.username(), "654321")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();
        String newToken = JsonPath.read(
                loginResult.getResponse().getContentAsString(StandardCharsets.UTF_8),
                "$.data.token"
        );

        mockMvc.perform(put("/api/profile/password")
                        .header("Authorization", "Bearer " + newToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(passwordBody("000000", "666666")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("原密码不正确"));

        MockMultipartFile avatar = new MockMultipartFile(
                "file", "avatar.png", "image/png", new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47}
        );
        MvcResult avatarResult = mockMvc.perform(multipart("/api/profile/avatar")
                        .file(avatar)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.avatar", startsWith("/uploads/avatars/")))
                .andReturn();
        String avatarUrl = JsonPath.read(
                avatarResult.getResponse().getContentAsString(StandardCharsets.UTF_8),
                "$.data.avatar"
        );
        Path storedFile = Path.of("target", "test-uploads").resolve(avatarUrl.substring("/uploads/".length()));
        org.junit.jupiter.api.Assertions.assertTrue(Files.exists(storedFile), storedFile.toString());

        MockMultipartFile invalid = new MockMultipartFile(
                "file", "avatar.txt", "text/plain", "not an image".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/profile/avatar")
                        .file(invalid)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("仅支持 JPG、PNG、WEBP 格式的图片"));
    }

    @Test
    void archiveProfileAndGoalVersioning() throws Exception {
        String token = registerAndGetToken("archive");

        mockMvc.perform(get("/api/archive")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.profileCompleteness").value(0))
                .andExpect(jsonPath("$.data.goalCompleteness").value(0))
                .andExpect(jsonPath("$.data.goalHistory").isEmpty());

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("undergraduateSchool", "某某大学");
        profile.put("undergraduateMajor", "软件工程");
        profile.put("gpa", 3.75);
        profile.put("englishLevel", "六级");
        profile.put("mathLevel", "一般");
        profile.put("targetMajor", "计算机科学与技术");
        profile.put("targetRegion", "北京、上海");
        profile.put("prepStartDate", "2026-12-01");
        profile.put("dailyStudyMinutes", 300);
        profile.put("crossMajor", false);

        mockMvc.perform(put("/api/archive/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(profile)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.profileCompleteness").value(100))
                .andExpect(jsonPath("$.data.profile.undergraduateSchool").value("某某大学"))
                .andExpect(jsonPath("$.data.profile.gpa").value(3.75))
                .andExpect(jsonPath("$.data.profile.crossMajor").value(false));

        Map<String, Object> goal = new LinkedHashMap<>();
        goal.put("targetSchool", "A大学");
        goal.put("targetMajor", "计算机科学与技术");
        goal.put("targetScore", 360);
        goal.put("examYear", 2027);
        goal.put("examSubjects", "思想政治理论、英语一、数学一、408");
        goal.put("dailyStudyMinutes", 300);

        mockMvc.perform(put("/api/archive/goal")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(goal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentGoal.versionNo").value(1))
                .andExpect(jsonPath("$.data.currentGoal.current").value(true))
                .andExpect(jsonPath("$.data.goalCompleteness").value(100))
                .andExpect(jsonPath("$.data.goalHistory.length()").value(1));

        // 内容完全一样时不生成新版本。
        mockMvc.perform(put("/api/archive/goal")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(goal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentGoal.versionNo").value(1))
                .andExpect(jsonPath("$.data.goalHistory.length()").value(1));

        // 修改目标 -> 生成 v2，v1 保留并标记为非当前。
        goal.put("targetSchool", "B大学");
        goal.put("targetScore", 380);
        mockMvc.perform(put("/api/archive/goal")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(goal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentGoal.versionNo").value(2))
                .andExpect(jsonPath("$.data.currentGoal.targetSchool").value("B大学"))
                .andExpect(jsonPath("$.data.goalHistory.length()").value(2))
                .andExpect(jsonPath("$.data.goalHistory[0].current").value(true))
                .andExpect(jsonPath("$.data.goalHistory[1].current").value(false));

        mockMvc.perform(get("/api/archive")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentGoal.versionNo").value(2))
                .andExpect(jsonPath("$.data.profile.undergraduateMajor").value("软件工程"));
    }

    @Test
    void archiveEndpointsRequireLogin() throws Exception {
        mockMvc.perform(get("/api/archive"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    private TestUser registerUser(String prefix) throws Exception {
        String username = prefix + System.nanoTime();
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

    private String passwordBody(String oldPassword, String newPassword) throws Exception {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("oldPassword", oldPassword);
        body.put("newPassword", newPassword);
        return objectMapper.writeValueAsString(body);
    }

    private String loginBody(String username, String password) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "username", username,
                "password", password
        ));
    }

    private record TestUser(String username, String token) {
    }
}
