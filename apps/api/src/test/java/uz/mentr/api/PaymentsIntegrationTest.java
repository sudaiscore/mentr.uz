package uz.mentr.api;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import uz.mentr.api.support.AbstractApiIntegrationTest;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PaymentsIntegrationTest extends AbstractApiIntegrationTest {

    @Test
    void paymentsSupportGenerationTransitionsAndOwnerReads() throws Exception {
        var family = createLinkedFamily("Payments");
        String teacherToken = loginAndGetAccessToken(family.teacher().getUser().getPhone(), "changeme1");
        String parentToken = loginAndGetAccessToken(family.parent().getUser().getPhone(), "changeme1");
        String studentToken = loginAndGetAccessToken(family.student().getUser().getPhone(), "changeme1");
        String firstBillingMonth = LocalDate.now().plusMonths(1).withDayOfMonth(1).toString();
        String secondBillingMonth = LocalDate.now().plusMonths(2).withDayOfMonth(1).toString();

        mockMvc.perform(post("/api/v1/payments/generate")
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "billingMonth": "%s" }
                                """.formatted(firstBillingMonth)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.created").value(1))
                .andExpect(jsonPath("$.data.skipped").value(0));

        MvcResult teacherListResult = mockMvc.perform(get("/api/v1/payments")
                        .header("Authorization", bearer(teacherToken))
                        .param("month", firstBillingMonth)
                        .param("studentId", family.student().getId().toString())
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].status").value("unpaid"))
                .andReturn();

        JsonNode teacherListJson = readBody(teacherListResult);
        String paymentId = teacherListJson.path("data").path("content").get(0).path("id").asText();
        assertThat(paymentId).isNotBlank();

        mockMvc.perform(post("/api/v1/payments/{id}/manual-transaction", paymentId)
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 200000,
                                  "method": "cash",
                                  "notes": "Paid at desk"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("partial"))
                .andExpect(jsonPath("$.data.outstandingAmount").value(250000.0));

        mockMvc.perform(post("/api/v1/payments/{id}/manual-transaction", paymentId)
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 300000,
                                  "method": "cash"
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/payments")
                        .header("Authorization", bearer(parentToken))
                        .param("month", firstBillingMonth)
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value(paymentId));

        mockMvc.perform(get("/api/v1/payments/{id}", paymentId)
                        .header("Authorization", bearer(studentToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("partial"));

        mockMvc.perform(post("/api/v1/payments/generate")
                        .header("Authorization", bearer(teacherToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "billingMonth": "%s" }
                                """.formatted(secondBillingMonth)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.created").value(1));

        MvcResult secondMonthList = mockMvc.perform(get("/api/v1/payments")
                        .header("Authorization", bearer(teacherToken))
                        .param("month", secondBillingMonth)
                        .param("studentId", family.student().getId().toString())
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andReturn();

        String cancellablePaymentId = readBody(secondMonthList)
                .path("data").path("content").get(0).path("id").asText();

        mockMvc.perform(post("/api/v1/payments/{id}/cancel", cancellablePaymentId)
                        .header("Authorization", bearer(teacherToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("cancelled"));
    }
}
