package feveid.notification.email;

import feveid.account.enums.AccountRole;
import feveid.member.entity.Member;
import feveid.member.enums.MemberStatus;
import feveid.notification.enums.NotificationCategory;
import feveid.notification.service.NotificationService;
import feveid.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Email cho thông báo quan trọng (requirements.md 2.7, 3.2, 5.5; Bài 17.4).
// EmailSender là mock (không gửi thư thật). Email gửi trên LUỒNG KHÁC (@Async) nên không kiểm tra ngay sau request được:
//   verify(..., timeout(5000))      = đợi TỐI ĐA 5 giây cho tới khi thấy lời gọi (thấy sớm thì qua sớm)
//   verify(..., after(1500).never()) = đợi ĐỦ 1,5 giây rồi chắc chắn là không có lời gọi nào
@TestPropertySource(properties = {
        "app.mail.enabled=true",
        "app.mail.base-url=https://fpteventclub.id.vn"
})
class NotificationEmailTest extends ApiTestSupport {

    private static final long WAIT_MS = 5000;

    @MockitoBean
    private EmailSender emailSender;
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private String presidentToken;
    private String hrToken;
    private Member an;

    // bcn (PRESIDENT), hr (HR), an, binh (thành viên), eva (đã bị loại → không thuộc "toàn CLB")
    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        createMember("bcn@feveid.test", AccountRole.PRESIDENT, "Pham BCN");
        createMember("hr@feveid.test", AccountRole.HR, "Le Thi HR");
        an = createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An");
        createMember("binh@feveid.test", AccountRole.MEMBER, "Tran Binh");
        Member eva = createMember("eva@feveid.test", AccountRole.MEMBER, "Bui Eva");
        eva.setMemberStatus(MemberStatus.DISQUALIFIED);
        memberRepository.save(eva);
        presidentToken = tokenOf("bcn@feveid.test");
        hrToken = tokenOf("hr@feveid.test");
    }

    // ---------- Có / không có email ----------

    @Test
    void importantClubNotification_emailsEveryRecipientOnce() throws Exception {
        postClub("Họp toàn CLB", "Thứ 7 họp ở phòng 301.", true).andExpect(status().isCreated());

        for (String to : List.of("an@feveid.test", "binh@feveid.test", "bcn@feveid.test", "hr@feveid.test")) {
            verify(emailSender, timeout(WAIT_MS)).send(eq(to), eq("[FEVeID] Họp toàn CLB"),
                    contains("Thứ 7 họp ở phòng 301."));
        }
        // Người bị loại không thuộc "toàn CLB" nên không có bản thông báo, cũng không có email
        verify(emailSender, after(1500).never()).send(eq("eva@feveid.test"), anyString(), anyString());
    }

    @Test
    void notImportant_sendsNoEmail() throws Exception {
        postClub("Nhắc nhẹ", "Nhớ mặc áo CLB.", false).andExpect(status().isCreated());

        verify(emailSender, after(1500).never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void emailContainsAbsoluteLink() throws Exception {
        asUser(post("/api/notifications"), presidentToken, """
                {"scope": "CLUB", "title": "Sự kiện mới", "body": "Xem lịch.", "link": "/app/events/5", "important": true}
                """).andExpect(status().isCreated());

        verify(emailSender, timeout(WAIT_MS)).send(eq("an@feveid.test"), anyString(),
                contains("https://fpteventclub.id.vn/app/events/5"));
    }

    // Thông báo hệ thống quan trọng (17.3): bị loại → tài khoản bị khóa, không đăng nhập đọc được → email là kênh duy nhất
    @Test
    void disqualified_memberStillGetsTheEmail() throws Exception {
        asUser(patch("/api/members/{id}/status", an.getId()), hrToken, "{\"status\": \"DISQUALIFIED\"}")
                .andExpect(status().isOk());

        verify(emailSender, timeout(WAIT_MS)).send(eq("an@feveid.test"), anyString(), contains("khóa"));
    }

    // ---------- Chỉ gửi sau khi commit ----------

    @Test
    void transactionRolledBack_sendsNoEmail() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);

        // Tạo thông báo quan trọng rồi lỗi trong CÙNG transaction → rollback: thông báo không còn, email không được gửi
        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
            notificationService.notifyMembers(List.of(an.getId()), NotificationCategory.MEMBER,
                    "Không được gửi", "Nội dung", null, true);
            throw new IllegalStateException("lỗi sau khi đã tạo thông báo");
        })).isInstanceOf(IllegalStateException.class);
        verify(emailSender, after(1500).never()).send(anyString(), anyString(), anyString());

        // Đối chứng: cùng thao tác mà commit được thì có email
        tx.executeWithoutResult(status -> notificationService.notifyMembers(List.of(an.getId()),
                NotificationCategory.MEMBER, "Được gửi", "Nội dung", null, true));
        verify(emailSender, timeout(WAIT_MS)).send(eq("an@feveid.test"), eq("[FEVeID] Được gửi"), anyString());
    }

    // ---------- Chạy nền, lỗi không lan ----------

    // Bưu điện chặn email của An → An không nhận được, nhưng những người sau vẫn nhận, và request vẫn 201
    @Test
    void oneRecipientFails_othersStillGetIt_requestStillSucceeds() throws Exception {
        doThrow(new MailSendException("hộp thư không tồn tại"))
                .when(emailSender).send(eq("an@feveid.test"), anyString(), anyString());

        postClub("Họp", "Nội dung", true).andExpect(status().isCreated());

        // Danh sách xếp theo email: an@ đứng trước binh@, bcn@, hr@ → lỗi ở người đầu không chặn người sau
        verify(emailSender, timeout(WAIT_MS)).send(eq("binh@feveid.test"), anyString(), anyString());
        verify(emailSender, timeout(WAIT_MS)).send(eq("bcn@feveid.test"), anyString(), anyString());
        verify(emailSender, timeout(WAIT_MS)).send(eq("hr@feveid.test"), anyString(), anyString());
    }

    // Bưu điện chậm: mỗi lần gửi bị giữ lại tới khi test cho phép. Nếu email gửi ngay trong request, request phải
    // đợi theo (và test thấy đã có thư được gửi xong). Với @Async: request trả 201 ngay, chưa thư nào gửi xong
    @Test
    void requestDoesNotWaitForEmails() throws Exception {
        CountDownLatch postOfficeOpen = new CountDownLatch(1);
        AtomicInteger delivered = new AtomicInteger();
        doAnswer(invocation -> {
            postOfficeOpen.await(10, TimeUnit.SECONDS);
            delivered.incrementAndGet();
            return null;
        }).when(emailSender).send(anyString(), anyString(), anyString());

        long start = System.nanoTime();
        postClub("Họp", "Nội dung", true).andExpect(status().isCreated());
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

        assertThat(delivered.get()).isZero();
        assertThat(elapsedMs).isLessThan(5000);

        postOfficeOpen.countDown();   // mở cửa bưu điện → luồng nền gửi nốt 4 thư
        verify(emailSender, timeout(WAIT_MS).times(4)).send(anyString(), anyString(), anyString());
    }

    // ---------- helpers ----------

    private ResultActions postClub(String title, String body, boolean important) throws Exception {
        return asUser(post("/api/notifications"), presidentToken, """
                {"scope": "CLUB", "title": "%s", "body": "%s", "important": %s}
                """.formatted(title, body, important));
    }

    private ResultActions asUser(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
                                 String token, String json) throws Exception {
        return mockMvc.perform(request.header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
