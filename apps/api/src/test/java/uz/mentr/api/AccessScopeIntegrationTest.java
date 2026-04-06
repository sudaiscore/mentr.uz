package uz.mentr.api;

import org.junit.jupiter.api.Test;
import uz.mentr.api.support.AbstractApiIntegrationTest;
import uz.mentr.api.user.profile.TeacherProfile;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccessScopeIntegrationTest extends AbstractApiIntegrationTest {

    @Test
    void parentAndStudentCanOnlyReadOwnedStudents() throws Exception {
        var family = createLinkedFamily("Access");
        TeacherProfile otherTeacher = createTeacher("Other Teacher", uniquePhone(), "changeme1");
        var otherStudent = createStudent(otherTeacher, "Other", "Student", uniquePhone(), "changeme1");

        String teacherToken = loginAndGetAccessToken(family.teacher().getUser().getPhone(), "changeme1");
        String parentToken = loginAndGetAccessToken(family.parent().getUser().getPhone(), "changeme1");
        String studentToken = loginAndGetAccessToken(family.student().getUser().getPhone(), "changeme1");

        mockMvc.perform(get("/api/v1/students/{id}", family.student().getId())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/students/{id}", otherStudent.getId())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/students/{id}", family.student().getId())
                        .header("Authorization", bearer(parentToken)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/students/{id}", otherStudent.getId())
                        .header("Authorization", bearer(parentToken)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/students/{id}", family.student().getId())
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/students/{id}", otherStudent.getId())
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isNotFound());
    }
}
