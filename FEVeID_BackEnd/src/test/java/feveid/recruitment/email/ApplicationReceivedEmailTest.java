package feveid.recruitment.email;

import com.jayway.jsonpath.JsonPath;
import feveid.account.enums.AccountRole;
import feveid.common.config.TimeConfig;
import feveid.notification.email.EmailSender;
import feveid.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Clock;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Email "đã nhận đơn" (Bài 20). EmailSender là mock; email gửi trên luồng khác (@Async) nên dùng timeout/after
@TestPropertySource(properties = "app.mail.enabled=true")
class ApplicationReceivedEmailTest extends ApiTestSupport {
    private static final long WAIT_MS = 5000;

    @MockitoBean
    private EmailSender emailSender;
    @MockitoBean
    private Clock clock;

    private long roundId;
    private long departmentId;

    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        when(clock.getZone()).thenReturn(TimeConfig.CLUB_ZONE);
        when(clock.instant()).thenReturn(
                LocalDateTime.parse("2026-12-03T10:00").atZone(TimeConfig.CLUB_ZONE).toInstant());
        createMember("hr@feveid.test", AccountRole.HR, "Le Thi HR");
        String hrToken = tokenOf("hr@feveid.test");
        departmentId = createDepartment("Ban Truyền thông").getId();
        String body = mockMvc.perform(post("/api/recruitment/rounds").header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"name": "Tuyển CTV Fall 2026", "opensAt": "2026-12-01T00:00:00+07:00",
                                 "closesAt": "2026-12-20T00:00:00+07:00", "departmentIds": [%d]}
                                """.formatted(departmentId)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        roundId = ((Number) JsonPath.read(body, "$.id")).longValue();
        mockMvc.perform(patch("/api/recruitment/rounds/" + roundId + "/open")
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"open\": true}"))
                .andExpect(status().isOk());
    }

    @Test
    void submit_emailsApplicant() throws Exception {
        apply("uv@gmail.com", "").andExpect(status().isCreated());

        verify(emailSender, timeout(WAIT_MS)).send(eq("uv@gmail.com"), eq(ApplicationReceivedEmailContent.SUBJECT),
                contains("Ban mong muốn: Ban Truyền thông"));
    }

    @Test
    void rejectedSubmit_orHoneypot_noEmail() throws Exception {
        apply("uv@gmail.com", "").andExpect(status().isCreated());
        verify(emailSender, timeout(WAIT_MS)).send(eq("uv@gmail.com"), anyString(), anyString());

        apply("uv@gmail.com", "").andExpect(status().isConflict());
        apply("bot@spam.com", "https://spam.com").andExpect(status().isCreated());

        verify(emailSender, after(1000).never()).send(eq("bot@spam.com"), anyString(), anyString());
        verify(emailSender, never()).send(eq("hr@feveid.test"), anyString(), anyString());
        // Đơn trùng email không gửi lần 2: tổng cộng chỉ 1 email tới uv@gmail.com
        verify(emailSender).send(eq("uv@gmail.com"), anyString(), anyString());
    }

    @Test
    void mailServerDown_applicationStillSaved() throws Exception {
        doThrow(new MailSendException("SMTP sập")).when(emailSender).send(anyString(), anyString(), anyString());

        apply("uv@gmail.com", "").andExpect(status().isCreated());

        verify(emailSender, timeout(WAIT_MS)).send(eq("uv@gmail.com"), anyString(), anyString());
        assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM recruitment_applications", Long.class)).isEqualTo(1);
    }

    private ResultActions apply(String email, String website) throws Exception {
        return mockMvc.perform(post("/api/public/recruitment/applications").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"roundId": %d, "departmentId": %d, "fullName": "Le Ung Vien", "email": "%s",
                         "phone": "0912345678", "school": "FPT University", "major": "SE", "cohort": "K20",
                         "introduction": "Giới thiệu", "website": "%s"}
                        """.formatted(roundId, departmentId, email, website)));
    }
}
