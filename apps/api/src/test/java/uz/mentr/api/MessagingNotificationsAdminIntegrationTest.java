package uz.mentr.api;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import uz.mentr.api.notification.NotificationEventType;
import uz.mentr.api.support.AbstractApiIntegrationTest;
import uz.mentr.api.user.UserRole;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MessagingNotificationsAdminIntegrationTest extends AbstractApiIntegrationTest {

    @Test
    void messagingAccessMatrixIsEnforced() throws Exception {
        var family = createLinkedFamily("Messages");
        String teacherToken = loginAndGetAccessToken(family.teacher().getUser().getPhone(), "changeme1");
        String parentToken = loginAndGetAccessToken(family.parent().getUser().getPhone(), "changeme1");
        String studentToken = loginAndGetAccessToken(family.student().getUser().getPhone(), "changeme1");

        MvcResult directConversation = mockMvc.perform(post("/api/v1/messages/conversations/direct/student/{studentId}", family.student().getId())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isCreated())
                .andReturn();
        String directConversationId = readBody(directConversation).path("data").path("id").asText();

        MvcResult groupConversation = mockMvc.perform(post("/api/v1/messages/conversations/group/{groupId}", family.group().getId())
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isCreated())
                .andReturn();
        String groupConversationId = readBody(groupConversation).path("data").path("id").asText();

        mockMvc.perform(get("/api/v1/messages/conversations/{id}", groupConversationId)
                        .header("Authorization", bearer(parentToken)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/messages/conversations/{id}", groupConversationId)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/messages/conversations/{id}/messages", groupConversationId)
                        .header("Authorization", bearer(studentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "body": "Can I answer here?", "messageType": "TEXT" }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/messages/conversations/{id}/messages", directConversationId)
                        .header("Authorization", bearer(studentToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "body": "Student reply", "messageType": "TEXT" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.body").value("Student reply"));
    }

    @Test
    void notificationsAreOwnerScopedAndAdminEndpointsStayRestricted() throws Exception {
        var family = createLinkedFamily("Notify");
        String teacherToken = loginAndGetAccessToken(family.teacher().getUser().getPhone(), "changeme1");
        String parentToken = loginAndGetAccessToken(family.parent().getUser().getPhone(), "changeme1");
        String studentToken = loginAndGetAccessToken(family.student().getUser().getPhone(), "changeme1");

        var superAdminPhone = uniquePhone();
        createUser(superAdminPhone, "changeme1", UserRole.SUPER_ADMIN, true);
        String superAdminToken = loginAndGetAccessToken(superAdminPhone, "changeme1");

        var parentNotification = createNotification(
                family.parent().getUser(),
                family.teacher(),
                NotificationEventType.system,
                "Parent only"
        );
        var studentNotification = createNotification(
                family.student().getUser(),
                family.teacher(),
                NotificationEventType.system,
                "Student only"
        );

        mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", bearer(parentToken))
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value(parentNotification.getId().toString()));

        mockMvc.perform(patch("/api/v1/notifications/{id}/read", parentNotification.getId())
                        .header("Authorization", bearer(parentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.read").value(true));

        mockMvc.perform(patch("/api/v1/notifications/{id}/read", studentNotification.getId())
                        .header("Authorization", bearer(parentToken)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", bearer(superAdminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalTeachers").exists());
    }
}
