package uz.mentr.api;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import uz.mentr.api.support.AbstractApiIntegrationTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthAndTeacherCrudIntegrationTest extends AbstractApiIntegrationTest {

    @Test
    void teacherCanRegisterLoginAndManageStudents() throws Exception {
        String phone = uniquePhone();
        String password = "changeme1";

        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Launch Teacher",
                                  "phone": "%s",
                                  "password": "%s"
                                }
                                """.formatted(phone, password)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.user.role").value("TEACHER"))
                .andExpect(jsonPath("$.data.redirectTo").value("/app/dashboard"))
                .andReturn();

        JsonNode registerJson = readBody(registerResult);
        String accessToken = registerJson.path("data").path("accessToken").asText();
        assertThat(accessToken).isNotBlank();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", bearer(accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("TEACHER"))
                .andExpect(jsonPath("$.data.profile.fullName").value("Launch Teacher"));

        String studentPhone = uniquePhone();
        mockMvc.perform(post("/api/v1/students")
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Alpha",
                                  "lastName": "Launch",
                                  "phone": "%s",
                                  "notes": "Launch readiness student"
                                }
                                """.formatted(studentPhone)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.fullName").value("Alpha Launch"));

        mockMvc.perform(get("/api/v1/students")
                        .header("Authorization", bearer(accessToken))
                        .param("search", "Alpha")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].fullName").value("Alpha Launch"));

        String loginToken = loginAndGetAccessToken(phone, password);
        assertThat(loginToken).isNotBlank();
    }
}
