package feveid.dashboard;

import feveid.account.enums.AccountRole;
import feveid.common.config.TimeConfig;
import feveid.department.entity.Department;
import feveid.department.entity.DepartmentMembership;
import feveid.department.enums.DepartmentPosition;
import feveid.event.entity.Event;
import feveid.event.entity.EventPhase;
import feveid.event.enums.EventPublication;
import feveid.event.enums.PhaseKind;
import feveid.member.entity.Member;
import feveid.member.enums.MemberStatus;
import feveid.point.entity.PointTransaction;
import feveid.point.enums.PointTransactionType;
import feveid.point.repository.PointTransactionRepository;
import feveid.registration.entity.Registration;
import feveid.registration.enums.RegistrationStatus;
import feveid.support.ApiTestSupport;
import feveid.term.entity.Term;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static feveid.dashboard.service.impl.DashboardServiceImpl.NOT_A_MANAGER;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Dashboard theo vai trò (requirements.md 10, Bài 17.1). "Hôm nay" = 01/12/2026 10:00 giờ VN (kỳ Fall 2026)
class DashboardTest extends ApiTestSupport {

    @MockitoBean
    private Clock clock;
    @Autowired
    private PointTransactionRepository pointTransactionRepository;

    private String hrToken;
    private String presidentToken;
    private String anToken;
    private String binhToken;
    private String chiToken;
    private String dungToken;

    // Dữ liệu dựng ở setUp:
    // - Ban "Sự kiện": An (Phó ban, CTV), Bình (thành viên, ACTIVE). Ban "Truyền thông": Chi. Ban "Hậu cần": trống.
    //   Dũng không có ban. HR, BCN không có ban
    // - Sự kiện đã công bố: Trại hè (07/2026), Hội thảo (10/2026), Đêm nhạc (11/2026), Ngày hội (đang diễn ra),
    //   Workshop (05/12), Giải chạy (10/12). Thêm 1 bản nháp + 1 sự kiện đã hủy
    // - Điểm: An tổ chức Đêm nhạc (+4, Fall), tham gia Hội thảo (+1, Fall), tham gia Trại hè (+1, Summer);
    //   Bình hỗ trợ Trại hè (+2, Summer); Chi tham gia Đêm nhạc (+1, Fall)
    // - Đăng ký của An: Workshop CONFIRMED, Ngày hội CHECKED_IN, Đêm nhạc CHECKED_IN (đã qua),
    //   Giải chạy CANCELLED, sự kiện đã hủy CONFIRMED
    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        createMember("hr@feveid.test", AccountRole.HR, "Le Thi HR");
        createMember("bcn@feveid.test", AccountRole.PRESIDENT, "Pham BCN");
        Member an = createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An");
        Member binh = createMember("binh@feveid.test", AccountRole.MEMBER, "Tran Binh");
        Member chi = createMember("chi@feveid.test", AccountRole.MEMBER, "Le Chi");
        createMember("dung@feveid.test", AccountRole.MEMBER, "Vo Dung");
        binh.setMemberStatus(MemberStatus.ACTIVE);
        memberRepository.save(binh);
        // Mặc định joinedAt = ngày chạy test (mới hơn mọi mốc khác) → đặt cố định cho timeline của An
        an.setJoinedAt(LocalDate.of(2026, 5, 1));
        an = memberRepository.save(an);
        hrToken = tokenOf("hr@feveid.test");
        presidentToken = tokenOf("bcn@feveid.test");
        anToken = tokenOf("an@feveid.test");
        binhToken = tokenOf("binh@feveid.test");
        chiToken = tokenOf("chi@feveid.test");
        dungToken = tokenOf("dung@feveid.test");

        Department events = createDepartment("Sự kiện");
        Department media = createDepartment("Truyền thông");
        createDepartment("Hậu cần");
        join(an, events, DepartmentPosition.VICE_LEADER);
        join(binh, events, DepartmentPosition.MEMBER);
        join(chi, media, DepartmentPosition.MEMBER);

        Term summer = createTerm("Summer 2026", "2026-05-01", "2026-08-31");
        Term fall = createTerm("Fall 2026", "2026-09-01", "2026-12-31");

        Event camp = event("Trại hè", EventPublication.PUBLISHED, "2026-07-10T08:00", "2026-07-12T17:00");
        Event seminar = event("Hội thảo", EventPublication.PUBLISHED, "2026-10-10T08:00", "2026-10-10T17:00");
        Event concert = event("Đêm nhạc", EventPublication.PUBLISHED, "2026-11-14T19:00", "2026-11-14T22:00");
        Event fair = event("Ngày hội", EventPublication.PUBLISHED, "2026-12-01T08:00", "2026-12-01T20:00");
        Event workshop = event("Workshop", EventPublication.PUBLISHED, "2026-12-05T08:00", "2026-12-05T17:00");
        Event race = event("Giải chạy", EventPublication.PUBLISHED, "2026-12-10T06:00", "2026-12-10T10:00");
        event("Bản nháp", EventPublication.DRAFT, "2026-12-20T08:00", "2026-12-20T17:00");
        Event cancelled = event("Đã hủy", EventPublication.CANCELLED, "2026-12-15T08:00", "2026-12-15T17:00");

        // Thứ tự ghi = thứ tự createdAt (hoạt động gần đây của ban xếp theo lúc ghi)
        point(an, camp, summer, PointTransactionType.ATTEND, 1);
        point(binh, camp, summer, PointTransactionType.SUPPORT, 2);
        point(an, seminar, fall, PointTransactionType.ATTEND, 1);
        point(an, concert, fall, PointTransactionType.ORGANIZE, 4);
        point(chi, concert, fall, PointTransactionType.ATTEND, 1);

        register(an, workshop, RegistrationStatus.CONFIRMED);
        register(an, fair, RegistrationStatus.CHECKED_IN);
        register(an, concert, RegistrationStatus.CHECKED_IN);
        register(an, race, RegistrationStatus.CANCELLED);
        register(an, cancelled, RegistrationStatus.CONFIRMED);

        setNow("2026-12-01T10:00");
    }

    // ---------- /api/dashboard/me ----------

    @Test
    void me_countsEventsAndPoints_listsOnlyActiveUpcomingRegistrations() throws Exception {
        asUser(get("/api/dashboard/me"), anToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.department.departmentName").value("Sự kiện"))
                .andExpect(jsonPath("$.department.position").value("VICE_LEADER"))
                .andExpect(jsonPath("$.eventsJoined").value(3))
                .andExpect(jsonPath("$.organized").value(1))
                .andExpect(jsonPath("$.supported").value(0))
                .andExpect(jsonPath("$.attended").value(2))
                .andExpect(jsonPath("$.currentTermName").value("Fall 2026"))
                .andExpect(jsonPath("$.termPoints").value(5))      // 4 + 1, không tính Summer
                .andExpect(jsonPath("$.lifetimePoints").value(6))
                // Ngày hội (đang diễn ra) trước Workshop; bỏ: Đêm nhạc (đã qua), Giải chạy (đã hủy đăng ký),
                // sự kiện bị hủy
                .andExpect(jsonPath("$.upcomingEvents.length()").value(2))
                .andExpect(jsonPath("$.upcomingEvents[0].name").value("Ngày hội"))
                .andExpect(jsonPath("$.upcomingEvents[0].status").value("ONGOING"))
                .andExpect(jsonPath("$.upcomingEvents[1].name").value("Workshop"))
                .andExpect(jsonPath("$.upcomingEvents[1].status").value("UPCOMING"))
                // Timeline: gia nhập, vào ban, Trại hè, Hội thảo, Đêm nhạc → 5 mốc, mới nhất trước
                .andExpect(jsonPath("$.recentActivities.length()").value(5))
                .andExpect(jsonPath("$.recentActivities[0].eventName").value("Đêm nhạc"))
                .andExpect(jsonPath("$.recentActivities[4].kind").value("JOINED"));
    }

    @Test
    void me_newMemberWithoutDepartment_hasEmptyDashboard() throws Exception {
        asUser(get("/api/dashboard/me"), dungToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.department").doesNotExist())
                .andExpect(jsonPath("$.eventsJoined").value(0))
                .andExpect(jsonPath("$.termPoints").value(0))
                .andExpect(jsonPath("$.upcomingEvents.length()").value(0))
                .andExpect(jsonPath("$.recentActivities.length()").value(1))
                .andExpect(jsonPath("$.recentActivities[0].kind").value("JOINED"));
    }

    @Test
    void me_notLoggedIn_returns401() throws Exception {
        mockMvc.perform(get("/api/dashboard/me")).andExpect(status().isUnauthorized());
    }

    // ---------- /api/dashboard/department ----------

    @Test
    void department_viceLeader_seesOwnDepartmentOnly() throws Exception {
        asUser(get("/api/dashboard/department"), anToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.departmentName").value("Sự kiện"))
                .andExpect(jsonPath("$.totalMembers").value(2))
                // đủ 4 trạng thái theo thứ tự enum, kể cả 0
                .andExpect(jsonPath("$.byStatus.length()").value(4))
                .andExpect(jsonPath("$.byStatus[0].status").value("CTV"))
                .andExpect(jsonPath("$.byStatus[0].count").value(1))
                .andExpect(jsonPath("$.byStatus[1].status").value("ACTIVE"))
                .andExpect(jsonPath("$.byStatus[1].count").value(1))
                .andExpect(jsonPath("$.byStatus[2].count").value(0))
                .andExpect(jsonPath("$.currentTermName").value("Fall 2026"))
                // An có 2 sự kiện Fall nhưng chỉ đếm 1 người; Bình chỉ tham gia ở Summer → không đếm
                .andExpect(jsonPath("$.membersInEvents").value(1))
                // 4 dòng của An + Bình, mới ghi nhất trước; không có dòng của Chi (ban khác)
                .andExpect(jsonPath("$.recentActivities.length()").value(4))
                .andExpect(jsonPath("$.recentActivities[0].memberName").value("Nguyen Van An"))
                .andExpect(jsonPath("$.recentActivities[0].eventName").value("Đêm nhạc"))
                .andExpect(jsonPath("$.recentActivities[0].role").value("ORGANIZE"))
                .andExpect(jsonPath("$.recentActivities[3].memberName").value("Nguyen Van An"))
                .andExpect(jsonPath("$.recentActivities[3].eventName").value("Trại hè"));
    }

    @Test
    void department_regularMemberOrNoDepartment_returns403() throws Exception {
        asUser(get("/api/dashboard/department"), binhToken)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(NOT_A_MANAGER));
        asUser(get("/api/dashboard/department"), dungToken)
                .andExpect(status().isForbidden());
        // HR không quản lý ban nào cũng không có dashboard ban (đã có dashboard toàn CLB)
        asUser(get("/api/dashboard/department"), hrToken)
                .andExpect(status().isForbidden());
    }

    // ---------- /api/dashboard/club ----------

    @Test
    void club_hr_seesClubWideNumbers() throws Exception {
        // Dũng bị loại: vẫn tính vào tổng, tách riêng ở byStatus, không tính vào "chưa có ban"
        Member dung = memberRepository.findByAccountEmail("dung@feveid.test").orElseThrow();
        dung.setMemberStatus(MemberStatus.DISQUALIFIED);
        memberRepository.save(dung);

        asUser(get("/api/dashboard/club"), hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMembers").value(6))
                .andExpect(jsonPath("$.byStatus[0].status").value("CTV"))
                .andExpect(jsonPath("$.byStatus[0].count").value(4))   // HR, BCN, An, Chi
                .andExpect(jsonPath("$.byStatus[1].count").value(1))   // Bình
                .andExpect(jsonPath("$.byStatus[2].count").value(0))
                .andExpect(jsonPath("$.byStatus[3].status").value("DISQUALIFIED"))
                .andExpect(jsonPath("$.byStatus[3].count").value(1))
                // xếp theo tên, ban trống vẫn có dòng 0
                .andExpect(jsonPath("$.byDepartment.length()").value(3))
                .andExpect(jsonPath("$.byDepartment[0].departmentName").value("Hậu cần"))
                .andExpect(jsonPath("$.byDepartment[0].memberCount").value(0))
                .andExpect(jsonPath("$.byDepartment[1].departmentName").value("Sự kiện"))
                .andExpect(jsonPath("$.byDepartment[1].memberCount").value(2))
                .andExpect(jsonPath("$.byDepartment[2].memberCount").value(1))
                .andExpect(jsonPath("$.withoutDepartment").value(2))   // HR, BCN
                .andExpect(jsonPath("$.totalDepartments").value(3))
                .andExpect(jsonPath("$.publishedEvents").value(6))     // không tính bản nháp, sự kiện đã hủy
                .andExpect(jsonPath("$.ongoingEvents.length()").value(1))
                .andExpect(jsonPath("$.ongoingEvents[0].name").value("Ngày hội"))
                .andExpect(jsonPath("$.upcomingEvents.length()").value(2))
                .andExpect(jsonPath("$.upcomingEvents[0].name").value("Workshop"))
                .andExpect(jsonPath("$.upcomingEvents[1].name").value("Giải chạy"))
                .andExpect(jsonPath("$.currentTermName").value("Fall 2026"))
                // Fall: An 5, Chi 1; Bình chỉ có điểm Summer
                .andExpect(jsonPath("$.topMembers.length()").value(2))
                .andExpect(jsonPath("$.topMembers[0].fullName").value("Nguyen Van An"))
                .andExpect(jsonPath("$.topMembers[0].points").value(5))
                .andExpect(jsonPath("$.topMembers[1].fullName").value("Le Chi"));
    }

    @Test
    void club_president_allowed_member_forbidden() throws Exception {
        asUser(get("/api/dashboard/club"), presidentToken).andExpect(status().isOk());
        asUser(get("/api/dashboard/club"), chiToken).andExpect(status().isForbidden());
    }

    @Test
    void noCurrentTerm_termNumbersAreEmpty() throws Exception {
        setNow("2027-01-15T10:00");  // chưa ai tạo kỳ Spring 2027; chỉ đọc nên không tự tạo

        asUser(get("/api/dashboard/me"), anToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentTermName").doesNotExist())
                .andExpect(jsonPath("$.termPoints").value(0))
                .andExpect(jsonPath("$.lifetimePoints").value(6))
                .andExpect(jsonPath("$.upcomingEvents.length()").value(0));
        asUser(get("/api/dashboard/department"), anToken)
                .andExpect(jsonPath("$.membersInEvents").value(0));
        asUser(get("/api/dashboard/club"), hrToken)
                .andExpect(jsonPath("$.currentTermName").doesNotExist())
                .andExpect(jsonPath("$.topMembers.length()").value(0))
                .andExpect(jsonPath("$.upcomingEvents.length()").value(0));
    }

    // ---------- helpers ----------

    private void setNow(String vnLocalDateTime) {
        when(clock.getZone()).thenReturn(TimeConfig.CLUB_ZONE);
        when(clock.instant()).thenReturn(vn(vnLocalDateTime));
    }

    private static Instant vn(String localDateTime) {
        return LocalDateTime.parse(localDateTime).atZone(TimeConfig.CLUB_ZONE).toInstant();
    }

    private void join(Member member, Department department, DepartmentPosition position) {
        membershipRepository.save(DepartmentMembership.builder()
                .member(member).department(department).position(position)
                .startDate(LocalDate.of(2026, 9, 1)).build());
    }

    private Term createTerm(String name, String start, String end) {
        return termRepository.save(Term.builder().name(name)
                .startDate(LocalDate.parse(start)).endDate(LocalDate.parse(end)).build());
    }

    // Lịch 3 giai đoạn: mở đăng ký từ 01/06/2026 → diễn ra lúc ongoing → kết thúc lúc completed (giờ VN)
    private Event event(String name, EventPublication publication, String ongoing, String completed) {
        Event event = Event.builder().name(name).publication(publication).build();
        event.replacePhases(List.of(
                EventPhase.builder().name("Sắp diễn ra").kind(PhaseKind.UPCOMING)
                        .startsAt(vn("2026-06-01T00:00")).build(),
                EventPhase.builder().name("Đang diễn ra").kind(PhaseKind.ONGOING)
                        .startsAt(vn(ongoing)).build(),
                EventPhase.builder().name("Đã kết thúc").kind(PhaseKind.COMPLETED)
                        .startsAt(vn(completed)).build()));
        return eventRepository.save(event);
    }

    private void point(Member member, Event event, Term term, PointTransactionType type, int amount) {
        pointTransactionRepository.save(PointTransaction.builder()
                .member(member).event(event).term(term).type(type).amount(amount).build());
    }

    private void register(Member member, Event event, RegistrationStatus status) {
        registrationRepository.save(Registration.builder()
                .member(member).event(event).status(status)
                .cancelledAt(status == RegistrationStatus.CANCELLED ? vn("2026-11-20T10:00") : null)
                // CHECK ở V11: CHECKED_IN bắt buộc có checked_in_at
                .checkedInAt(status == RegistrationStatus.CHECKED_IN ? vn("2026-11-14T19:00") : null)
                .build());
    }

    private ResultActions asUser(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mockMvc.perform(request.header("Authorization", "Bearer " + token));
    }
}
