package feveid.notification;

import com.jayway.jsonpath.JsonPath;
import feveid.account.enums.AccountRole;
import feveid.common.config.TimeConfig;
import feveid.department.entity.Department;
import feveid.member.entity.Member;
import feveid.member.enums.MemberStatus;
import feveid.member.events.MemberStatusChangedEvent;
import feveid.point.entity.PointTransaction;
import feveid.point.enums.PointTransactionType;
import feveid.point.repository.PointTransactionRepository;
import feveid.shop.entity.Reward;
import feveid.shop.repository.RewardRepository;
import feveid.shop.service.ShopService;
import feveid.support.ApiTestSupport;
import feveid.term.entity.Term;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Thông báo tự phát từ các sự kiện nghiệp vụ (domain event, Bài 17.3).
// Mọi test gọi API thật rồi đọc thẳng bảng notifications/notification_recipients (cách đọc qua API đã có ở NotificationTest).
// Cách làm chung: dựng dữ liệu → forgetNotifications() (xóa thông báo sinh ra lúc dựng) → làm việc cần kiểm tra
// → chỉ còn thông báo của việc đó, nên "người không liên quan không nhận gì" là kiểm tra chặt (hộp thư rỗng).
class AutoNotificationTest extends ApiTestSupport {

    // Listener phụ chỉ để chứng minh "cùng transaction" (xem test rollback). Mặc định tắt
    @TestConfiguration
    static class FailingListenerConfig {
        @Bean
        FailingStatusListener failingStatusListener(JdbcTemplate jdbcTemplate) {
            return new FailingStatusListener(jdbcTemplate);
        }
    }

    static class FailingStatusListener {
        private final JdbcTemplate jdbcTemplate;
        volatile boolean fail;
        // Số thông báo nhìn thấy TRONG transaction lúc listener này chạy (qua cùng connection)
        volatile long notificationsSeenInsideTransaction = -1;

        FailingStatusListener(JdbcTemplate jdbcTemplate) {
            this.jdbcTemplate = jdbcTemplate;
        }

        // Phải chạy SAU NotificationEventListener để thông báo đã được ghi rồi mới nổ. Không dùng @EventListener + @Order:
        // listener không gắn @Order mặc định cũng là LOWEST_PRECEDENCE, nên hai bên "hòa" và ai chạy trước chỉ phụ thuộc
        // thứ tự Spring đăng ký bean (đã thử bỏ @Order, test vẫn xanh = dòng đó không có tác dụng).
        // BEFORE_COMMIT: chạy ngay trước lúc commit, tức là luôn SAU mọi @EventListener thường (chúng chạy ngay lúc
        // publishEvent), nhưng vẫn còn TRONG transaction → ném lỗi ở đây vẫn rollback cả nghiệp vụ lẫn thông báo
        @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
        void on(MemberStatusChangedEvent event) {
            if (!fail) {
                return;
            }
            notificationsSeenInsideTransaction =
                    jdbcTemplate.queryForObject("SELECT COUNT(*) FROM notifications", Long.class);
            throw new IllegalStateException("listener cố tình ném lỗi");
        }
    }

    @MockitoBean
    private Clock clock;
    @Autowired
    private FailingStatusListener failingListener;
    @Autowired
    private ShopService shopService;
    @Autowired
    private RewardRepository rewardRepository;
    @Autowired
    private PointTransactionRepository pointTransactionRepository;

    private static final String BEFORE_REGISTRATION = "2026-11-25T10:00";
    private static final String REGISTRATION_OPEN = "2026-11-26T10:00";
    private static final String ONGOING = "2026-12-05T09:00";
    private static final String AFTER = "2026-12-06T10:00";

    private static final String SCHEDULE = """
            {"phases": [
              {"name": "Coming soon", "startsAt": "2026-12-01T00:00:00+07:00", "kind": "UPCOMING"},
              {"name": "Check-in",    "startsAt": "2026-12-05T08:00:00+07:00", "kind": "ONGOING"},
              {"name": "Done",        "startsAt": "2026-12-05T17:00:00+07:00", "kind": "COMPLETED"}
            ]}
            """;

    private String hrToken;
    private String anToken;
    private String binhToken;
    private Member hr;
    private Member bcn;
    private Member an;
    private Member binh;
    private Member chi;
    private Member dung;
    private Member em;
    private Member eva;

    // hr (HR), bcn (PRESIDENT), an, binh, chi, dung, em (thành viên thường), eva (bị loại)
    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        failingListener.fail = false;
        failingListener.notificationsSeenInsideTransaction = -1;
        hr = createMember("hr@feveid.test", AccountRole.HR, "Le Thi HR");
        bcn = createMember("bcn@feveid.test", AccountRole.PRESIDENT, "Pham BCN");
        an = createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An");
        binh = createMember("binh@feveid.test", AccountRole.MEMBER, "Tran Binh");
        chi = createMember("chi@feveid.test", AccountRole.MEMBER, "Pham Chi");
        dung = createMember("dung@feveid.test", AccountRole.MEMBER, "Le Dung");
        em = createMember("em@feveid.test", AccountRole.MEMBER, "Vo Em");
        eva = createMember("eva@feveid.test", AccountRole.MEMBER, "Bui Eva");
        eva.setMemberStatus(MemberStatus.DISQUALIFIED);
        memberRepository.save(eva);
        hrToken = tokenOf("hr@feveid.test");
        anToken = tokenOf("an@feveid.test");
        binhToken = tokenOf("binh@feveid.test");
        setNow("2026-12-01T10:00");
    }

    // ---------- 1. Chốt sự kiện ----------

    @Test
    void finalizeEvent_eachPersonAwardedGetsOneNotificationWithRealRoleAndPoints() throws Exception {
        long eventId = prepareEventWithAttendance();
        setNow(AFTER);
        forgetNotifications();

        finalizeEvent(eventId, "[" + an.getId() + "]", "[" + binh.getId() + "]").andExpect(status().isOk());

        Map<String, Object> anNote = onlyNotificationOf(an);
        assertThat(anNote).containsEntry("title", "Bạn được +4 điểm (Tổ chức)")
                .containsEntry("body", "Bạn được +4 điểm (Tổ chức) từ sự kiện \"Đêm nhạc\".")
                .containsEntry("category", "EVENT")
                .containsEntry("scope", "PERSONAL")
                .containsEntry("link", "/app/points")
                .containsEntry("important", false)
                .containsEntry("created_by_member_id", null);   // hệ thống gửi
        assertThat(onlyNotificationOf(binh)).containsEntry("title", "Bạn được +2 điểm (Hỗ trợ)");
        assertThat(onlyNotificationOf(chi)).containsEntry("title", "Bạn được +1 điểm (Tham gia)");
        assertThat(onlyNotificationOf(em)).containsEntry("title", "Bạn được +1 điểm (Tham gia)");

        // Chi và Em cùng vai trò + cùng điểm → chung 1 thông báo (2 người nhận): tổng 3 thông báo, 4 người nhận
        assertThat(countRows("notifications")).isEqualTo(3);
        assertThat(countRows("notification_recipients")).isEqualTo(4);
        // Người không được điểm (dung đăng ký không đến, hr, bcn, eva) và khách không có tài khoản: không nhận gì
        for (Member m : List.of(dung, hr, bcn, eva)) {
            assertThat(notificationsOf(m)).as(m.getFullName()).isEmpty();
        }
    }

    @Test
    void finalizeEvent_beforeCompleted_returns409AndSendsNothing() throws Exception {
        long eventId = prepareEventWithAttendance();
        setNow(ONGOING);   // chưa COMPLETED
        forgetNotifications();

        finalizeEvent(eventId, "[" + an.getId() + "]", "[]").andExpect(status().isConflict());

        assertThat(countRows("notifications")).isZero();
    }

    // ---------- 2. Hủy sự kiện ----------

    @Test
    void cancelEvent_notifiesOnlyMembersWithActiveRegistration() throws Exception {
        setNow(BEFORE_REGISTRATION);
        long eventId = createPublishedEvent("Đêm nhạc");
        setNow(REGISTRATION_OPEN);
        register(eventId, "an@feveid.test");
        long binhRegistration = register(eventId, "binh@feveid.test");
        asUser(post("/api/registrations/" + binhRegistration + "/cancel"), null, binhToken).andExpect(status().isOk());
        registerGuest(eventId, "khach@gmail.com");
        forgetNotifications();

        asUser(post("/api/events/" + eventId + "/cancel"), null, hrToken).andExpect(status().isOk());

        Map<String, Object> note = onlyNotificationOf(an);
        assertThat(note).containsEntry("title", "Sự kiện \"Đêm nhạc\" đã bị hủy")
                .containsEntry("category", "EVENT")
                .containsEntry("scope", "PERSONAL")
                .containsEntry("important", true)
                .containsEntry("link", "/app/my-events");
        assertThat((String) note.get("body")).contains("Đêm nhạc");
        // Binh đã tự hủy đăng ký, Chi không đăng ký, khách không có tài khoản
        assertThat(countRows("notification_recipients")).isEqualTo(1);

        // Hủy lần hai → 409, không gửi thêm
        asUser(post("/api/events/" + eventId + "/cancel"), null, hrToken).andExpect(status().isConflict());
        assertThat(countRows("notifications")).isEqualTo(1);
    }

    // ---------- 3. Công bố sự kiện ----------

    @Test
    void publishEvent_notifiesEveryoneNotDisqualified() throws Exception {
        setNow(BEFORE_REGISTRATION);
        long eventId = createDraftEventWithSchedule("Đêm nhạc");
        forgetNotifications();

        asUser(post("/api/events/" + eventId + "/publish"), null, hrToken).andExpect(status().isOk());

        // 1 thông báo toàn CLB, 7 người nhận (8 thành viên trừ Eva bị loại)
        assertThat(countRows("notifications")).isEqualTo(1);
        assertThat(countRows("notification_recipients")).isEqualTo(7);
        Map<String, Object> note = onlyNotificationOf(binh);
        assertThat(note).containsEntry("title", "Sự kiện mới: Đêm nhạc")
                .containsEntry("scope", "CLUB")
                .containsEntry("category", "EVENT")
                .containsEntry("important", false)
                .containsEntry("link", "/events/" + eventId)
                .containsEntry("created_by_member_id", null);
        assertThat(notificationsOf(eva)).isEmpty();
        assertThat(notificationsOf(hr)).hasSize(1);   // người bấm công bố cũng là thành viên nên cũng nhận

        // Công bố lần hai → 409, không gửi thêm
        asUser(post("/api/events/" + eventId + "/publish"), null, hrToken).andExpect(status().isConflict());
        assertThat(countRows("notifications")).isEqualTo(1);
    }

    @Test
    void publishEvent_withoutSchedule_returns400AndSendsNothing() throws Exception {
        setNow(BEFORE_REGISTRATION);
        long eventId = createEvent("Chưa có lịch");
        forgetNotifications();

        asUser(post("/api/events/" + eventId + "/publish"), null, hrToken).andExpect(status().isBadRequest());

        assertThat(countRows("notifications")).isZero();
    }

    // ---------- 4. Đổi trạng thái ----------

    @Test
    void changeStatus_notifiesTheMember_importantOnlyWhenDisqualified() throws Exception {
        patchStatus(an, "ACTIVE").andExpect(status().isOk());

        Map<String, Object> first = onlyNotificationOf(an);
        assertThat(first).containsEntry("title", "Trạng thái thành viên của bạn đã thay đổi")
                .containsEntry("body", "Trạng thái của bạn đã đổi từ Cộng tác viên sang Đang hoạt động.")
                .containsEntry("category", "MEMBER")
                .containsEntry("important", false);

        patchStatus(an, "DISQUALIFIED").andExpect(status().isOk());

        List<Map<String, Object>> all = notificationsOf(an);
        assertThat(all).hasSize(2);
        assertThat(all.get(1)).containsEntry("important", true);
        assertThat((String) all.get(1).get("body")).contains("sang Đã loại").contains("bị khóa");
        // Người khác không nhận gì
        assertThat(notificationsOf(binh)).isEmpty();
        assertThat(notificationsOf(hr)).isEmpty();
    }

    @Test
    void changeStatus_invalidTransition_returns409AndSendsNothing() throws Exception {
        patchStatus(eva, "ACTIVE").andExpect(status().isConflict());   // DISQUALIFIED không về lại được

        assertThat(countRows("notifications")).isZero();
    }

    @Test
    void changeStatus_ofYourself_doesNotNotifyYou() throws Exception {
        patchStatus(hr, "ACTIVE").andExpect(status().isOk());

        assertThat(countRows("notifications")).isZero();
    }

    // ---------- 5. Đổi vai trò ----------

    @Test
    void changeRole_notifiesOnlyWhenRoleActuallyChanges() throws Exception {
        patchRole(binh, "PRESIDENT").andExpect(status().isOk());

        Map<String, Object> note = onlyNotificationOf(binh);
        assertThat(note).containsEntry("title", "Vai trò của bạn đã thay đổi")
                .containsEntry("body", "Vai trò của bạn trong CLB đã đổi từ Thành viên sang Ban Chủ nhiệm.")
                .containsEntry("category", "MEMBER");

        // Gửi lại đúng vai trò hiện tại: không đổi gì → không thông báo
        patchRole(binh, "PRESIDENT").andExpect(status().isOk());
        assertThat(countRows("notifications")).isEqualTo(1);

        // Tự đổi vai trò của mình bị chặn → không thông báo
        patchRole(hr, "MEMBER").andExpect(status().isConflict());
        assertThat(countRows("notifications")).isEqualTo(1);
        assertThat(notificationsOf(an)).isEmpty();
    }

    // ---------- 6. Gán / chuyển ban, đổi chức vụ, rút khỏi ban ----------

    @Test
    void department_assignMoveChangePositionAndRemove_eachNotifiesTheMember() throws Exception {
        Department events = createDepartment("Sự kiện");
        Department media = createDepartment("Truyền thông");

        assign(an, events, "VICE_LEADER").andExpect(status().isOk());
        assertThat(onlyNotificationOf(an)).containsEntry("title", "Bạn đã vào ban \"Sự kiện\" (Phó ban)")
                .containsEntry("category", "MEMBER");

        // Gửi lại đúng ban + chức vụ: không đổi gì → không thông báo
        assign(an, events, "VICE_LEADER").andExpect(status().isOk());
        assertThat(notificationsOf(an)).hasSize(1);

        // Cùng ban, đổi chức vụ
        assign(an, events, "MEMBER").andExpect(status().isOk());
        assertThat(notificationsOf(an).get(1))
                .containsEntry("title", "Chức vụ của bạn ở ban \"Sự kiện\" đã thay đổi")
                .containsEntry("body", "Chức vụ của bạn ở ban \"Sự kiện\" đã đổi từ Phó ban thành Thành viên.");

        // Sang ban khác
        assign(an, media, "MEMBER").andExpect(status().isOk());
        assertThat(notificationsOf(an).get(2))
                .containsEntry("title", "Bạn được chuyển sang ban \"Truyền thông\" (Thành viên)")
                .containsEntry("body", "Bạn được chuyển từ ban \"Sự kiện\" (Thành viên) sang ban \"Truyền thông\" (Thành viên).");

        // Rút khỏi ban
        asUser(delete("/api/members/" + an.getId() + "/department"), null, hrToken).andExpect(status().isNoContent());
        assertThat(notificationsOf(an).get(3))
                .containsEntry("title", "Bạn đã được rút khỏi ban")
                .containsEntry("body", "Bạn không còn ở ban \"Truyền thông\" nữa.");

        // Rút khi không còn ban → 404, không gửi thêm
        asUser(delete("/api/members/" + an.getId() + "/department"), null, hrToken).andExpect(status().isNotFound());
        assertThat(notificationsOf(an)).hasSize(4);
        assertThat(notificationsOf(binh)).isEmpty();
    }

    @Test
    void department_hrAssigningThemself_doesNotNotifyThem() throws Exception {
        Department events = createDepartment("Sự kiện");

        assign(hr, events, "MEMBER").andExpect(status().isOk());

        assertThat(countRows("notifications")).isZero();
    }

    // ---------- 7. Điều chỉnh điểm tay ----------

    @Test
    void adjustPoints_notifiesWithReason_failureSendsNothing_selfSkipped() throws Exception {
        adjust(an, 5, "Hỗ trợ ngoài lịch").andExpect(status().isCreated());

        Map<String, Object> note = onlyNotificationOf(an);
        assertThat(note).containsEntry("title", "Điểm của bạn được điều chỉnh (+5 điểm)")
                .containsEntry("category", "POINTS")
                .containsEntry("link", "/app/points");
        assertThat((String) note.get("body")).contains("+5 điểm").contains("Fall 2026").contains("Hỗ trợ ngoài lịch");

        // Trừ được (số dư 5, trừ 3) → thông báo có dấu âm
        adjust(an, -3, "Trừ nhầm").andExpect(status().isCreated());
        assertThat(notificationsOf(an).get(1)).containsEntry("title", "Điểm của bạn được điều chỉnh (-3 điểm)");

        // Trừ quá số dư → 409, không gửi thêm
        adjust(an, -999, "Quá tay").andExpect(status().isConflict());
        assertThat(notificationsOf(an)).hasSize(2);

        // HR tự cộng điểm cho mình: không báo lại
        adjust(hr, 1, "Tự cộng").andExpect(status().isCreated());
        assertThat(notificationsOf(hr)).isEmpty();
        assertThat(notificationsOf(binh)).isEmpty();
    }

    // ---------- 8. Shop ----------

    @Test
    void shop_deliverAndStaffCancelNotifyTheOwner_ownerSelfCancelDoesNot() throws Exception {
        Term fall = termRepository.save(Term.builder().name("Fall 2026")
                .startDate(LocalDate.of(2026, 9, 1)).endDate(LocalDate.of(2026, 12, 31)).shopOpen(true).build());
        Reward shirt = rewardRepository.save(Reward.builder().term(fall).name("Áo CLB").pointCost(10).quantity(10).build());
        pointTransactionRepository.save(PointTransaction.builder().member(an).term(fall).amount(50)
                .type(PointTransactionType.ADJUSTMENT).reason("seed").build());
        long delivered = shopService.redeem("an@feveid.test", shirt.getId()).id();
        long cancelledByHr = shopService.redeem("an@feveid.test", shirt.getId()).id();
        long cancelledByOwner = shopService.redeem("an@feveid.test", shirt.getId()).id();
        forgetNotifications();

        // HR trao quà
        asUser(post("/api/redemptions/" + delivered + "/deliver"), null, hrToken).andExpect(status().isOk());
        assertThat(onlyNotificationOf(an)).containsEntry("title", "Quà của bạn đã được trao")
                .containsEntry("body", "Món quà \"Áo CLB\" đã được trao cho bạn.")
                .containsEntry("category", "SHOP")
                .containsEntry("link", "/app/shop");
        // Trao lại → 409, không gửi thêm
        asUser(post("/api/redemptions/" + delivered + "/deliver"), null, hrToken).andExpect(status().isConflict());
        assertThat(notificationsOf(an)).hasSize(1);

        // HR hủy giúp → chủ lượt đổi được báo, kèm số điểm hoàn
        asUser(post("/api/redemptions/" + cancelledByHr + "/cancel"), null, hrToken).andExpect(status().isOk());
        assertThat(notificationsOf(an).get(1)).containsEntry("title", "Lượt đổi quà của bạn đã bị hủy")
                .containsEntry("category", "SHOP");
        assertThat((String) notificationsOf(an).get(1).get("body")).contains("Áo CLB").contains("10 điểm đã được hoàn lại");

        // Chủ lượt tự hủy → không báo cho chính họ
        asUser(post("/api/redemptions/" + cancelledByOwner + "/cancel"), null, anToken).andExpect(status().isOk());
        assertThat(notificationsOf(an)).hasSize(2);
        assertThat(countRows("notifications")).isEqualTo(2);
    }

    // ---------- Cùng transaction: nghiệp vụ rollback thì thông báo cũng mất ----------

    @Test
    void listenerFailure_rollsBackBusinessChangeAndNotificationTogether() throws Exception {
        failingListener.fail = true;

        // Listener thông báo (@EventListener) chạy ngay lúc publishEvent, ghi thông báo; listener phụ (BEFORE_COMMIT)
        // chạy sau, lúc sắp commit, rồi ném lỗi
        patchStatus(an, "ACTIVE").andExpect(status().isInternalServerError());

        // 1) Lúc listener phụ chạy, thông báo đã nằm trong DB (thấy được qua cùng connection) → listener thông báo
        //    thật sự chạy TRONG transaction của nghiệp vụ
        assertThat(failingListener.notificationsSeenInsideTransaction).isEqualTo(1);
        // 2) Sau rollback: cả thao tác nghiệp vụ lẫn thông báo đều không còn
        assertThat(memberRepository.findById(an.getId()).orElseThrow().getMemberStatus()).isEqualTo(MemberStatus.CTV);
        assertThat(countRows("notifications")).isZero();
        assertThat(countRows("notification_recipients")).isZero();
        assertThat(countRows("member_changes WHERE type = 'STATUS' AND from_value IS NOT NULL")).isZero();

        // Tắt lỗi: cùng thao tác thành công, đủ cả hai
        failingListener.fail = false;
        patchStatus(an, "ACTIVE").andExpect(status().isOk());
        assertThat(memberRepository.findById(an.getId()).orElseThrow().getMemberStatus()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(notificationsOf(an)).hasSize(1);
    }

    // ---------- helpers: dựng sự kiện ----------

    private long createEvent(String name) throws Exception {
        return idOf(asUser(post("/api/events"), """
                {"name": "%s", "visibility": "PUBLIC", "capacity": 100,
                 "registrationOpensAt": "2026-11-25T00:00:00+07:00",
                 "registrationClosesAt": "2026-12-04T23:59:00+07:00"}
                """.formatted(name), hrToken));
    }

    private long createDraftEventWithSchedule(String name) throws Exception {
        long eventId = createEvent(name);
        asUser(put("/api/events/" + eventId + "/phases"), SCHEDULE, hrToken).andExpect(status().isOk());
        return eventId;
    }

    private long createPublishedEvent(String name) throws Exception {
        long eventId = createDraftEventWithSchedule(name);
        asUser(post("/api/events/" + eventId + "/publish"), null, hrToken).andExpect(status().isOk());
        return eventId;
    }

    // An (tổ chức, có check-in), Binh (hỗ trợ, không đăng ký), Chi + Em (tham gia: đăng ký + check-in),
    // Dung (đăng ký, không đến), một khách có check-in
    private long prepareEventWithAttendance() throws Exception {
        setNow(BEFORE_REGISTRATION);
        long eventId = createPublishedEvent("Đêm nhạc");
        setNow(REGISTRATION_OPEN);
        long anRegistration = register(eventId, "an@feveid.test");
        long chiRegistration = register(eventId, "chi@feveid.test");
        long emRegistration = register(eventId, "em@feveid.test");
        register(eventId, "dung@feveid.test");
        long guestRegistration = registerGuest(eventId, "khach@gmail.com");
        setNow(ONGOING);
        for (long registrationId : List.of(anRegistration, chiRegistration, emRegistration, guestRegistration)) {
            asUser(post("/api/events/" + eventId + "/registrations/" + registrationId + "/check-in"), null, hrToken)
                    .andExpect(status().isOk());
        }
        return eventId;
    }

    private long register(long eventId, String email) throws Exception {
        return idOf(asUser(post("/api/registrations"), "{\"eventId\": " + eventId + "}", tokenOf(email)));
    }

    private long registerGuest(long eventId, String email) throws Exception {
        return idOf(mockMvc.perform(post("/api/public/events/" + eventId + "/registrations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"fullName": "Khach", "email": "%s", "phone": "0912345678", "school": "SE190000"}
                        """.formatted(email))));
    }

    private ResultActions finalizeEvent(long eventId, String organizerIds, String supporterIds) throws Exception {
        return asUser(post("/api/events/" + eventId + "/finalization"), """
                {"organizerIds": %s, "supporterIds": %s}
                """.formatted(organizerIds, supporterIds), hrToken);
    }

    // ---------- helpers: các API khác ----------

    private ResultActions patchStatus(Member member, String status) throws Exception {
        return asUser(patch("/api/members/" + member.getId() + "/status"), "{\"status\": \"" + status + "\"}", hrToken);
    }

    private ResultActions patchRole(Member member, String role) throws Exception {
        return asUser(patch("/api/members/" + member.getId() + "/role"), "{\"role\": \"" + role + "\"}", hrToken);
    }

    private ResultActions assign(Member member, Department department, String position) throws Exception {
        return asUser(put("/api/members/" + member.getId() + "/department"), """
                {"departmentId": %d, "position": "%s"}
                """.formatted(department.getId(), position), hrToken);
    }

    private ResultActions adjust(Member member, int amount, String reason) throws Exception {
        return asUser(post("/api/members/" + member.getId() + "/points/adjustments"), """
                {"amount": %d, "reason": "%s"}
                """.formatted(amount, reason), hrToken);
    }

    // ---------- helpers: đọc thông báo ----------

    // Thông báo của một người, cũ → mới. Đọc thẳng DB (không qua đăng nhập) nên đọc được cả người đã bị loại
    private List<Map<String, Object>> notificationsOf(Member member) {
        return jdbcTemplate.queryForList("""
                SELECT n.scope, n.category, n.title, n.body, n.link, n.important, n.created_by_member_id
                FROM notifications n JOIN notification_recipients r ON r.notification_id = n.id
                WHERE r.member_id = ? ORDER BY n.id
                """, member.getId());
    }

    private Map<String, Object> onlyNotificationOf(Member member) {
        List<Map<String, Object>> list = notificationsOf(member);
        assertThat(list).as("thông báo của " + member.getFullName()).hasSize(1);
        return list.get(0);
    }

    // Bỏ các thông báo sinh ra lúc dựng dữ liệu (vd công bố sự kiện) để chỉ còn thông báo của việc đang kiểm tra
    private void forgetNotifications() {
        jdbcTemplate.update("DELETE FROM notifications");   // người nhận xóa theo (ON DELETE CASCADE)
    }

    private long countRows(String tableAndCondition) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + tableAndCondition, Long.class);
    }

    private void setNow(String vnLocalDateTime) {
        when(clock.getZone()).thenReturn(TimeConfig.CLUB_ZONE);
        when(clock.instant()).thenReturn(
                LocalDateTime.parse(vnLocalDateTime).atZone(TimeConfig.CLUB_ZONE).toInstant());
    }

    private static long idOf(ResultActions created) throws Exception {
        String body = created.andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private ResultActions asUser(MockHttpServletRequestBuilder request, String json, String token) throws Exception {
        request.header("Authorization", "Bearer " + token);
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }
}
