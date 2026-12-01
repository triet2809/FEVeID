package feveid.notification;

import com.jayway.jsonpath.JsonPath;
import feveid.account.enums.AccountRole;
import feveid.department.entity.Department;
import feveid.department.entity.DepartmentMembership;
import feveid.department.enums.DepartmentPosition;
import feveid.member.entity.Member;
import feveid.member.enums.MemberStatus;
import feveid.notification.enums.NotificationCategory;
import feveid.notification.service.NotificationService;
import feveid.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static feveid.notification.service.impl.NotificationServiceImpl.CLUB_WITHOUT_DEPARTMENTS;
import static feveid.notification.service.impl.NotificationServiceImpl.DEPARTMENT_NOT_FOUND;
import static feveid.notification.service.impl.NotificationServiceImpl.DEPARTMENT_REQUIRED;
import static feveid.notification.service.impl.NotificationServiceImpl.MANAGER_OWN_DEPARTMENT_ONLY;
import static feveid.notification.service.impl.NotificationServiceImpl.NOTIFICATION_NOT_FOUND;
import static feveid.notification.service.impl.NotificationServiceImpl.NOT_ALLOWED_TO_POST;
import static feveid.notification.service.impl.NotificationServiceImpl.NOT_YOUR_NOTIFICATION;
import static feveid.notification.service.impl.NotificationServiceImpl.PERSONAL_NOT_ALLOWED;
import static feveid.notification.service.impl.NotificationServiceImpl.SYSTEM_NOTIFICATION_READONLY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Thông báo (requirements.md 2.7, 3.2, 5.5, 8; Bài 17.2)
class NotificationTest extends ApiTestSupport {

    @Autowired
    private NotificationService notificationService;

    private final Map<String, String> tokens = new HashMap<>();

    private Department events;
    private Department media;
    private Department logistics;

    // Dữ liệu dựng ở setUp (11 thành viên):
    // - bcn: PRESIDENT; hr: HR (không có ban)
    // - Ban "Sự kiện": leader (Trưởng ban), an (thành viên). Ban "Truyền thông": leader2 (Trưởng ban), binh.
    //   Ban "Hậu cần": chi
    // - mover: đã RỜI "Sự kiện", hiện ở "Truyền thông"; former: đã rời "Sự kiện", không còn ban nào
    // - dung: không có ban; eva: bị loại (DISQUALIFIED)
    @BeforeEach
    void setUp() {
        cleanDatabase();
        tokens.clear();
        createMember("bcn@feveid.test", AccountRole.PRESIDENT, "Pham BCN");
        createMember("hr@feveid.test", AccountRole.HR, "Le Thi HR");
        Member leader = createMember("leader@feveid.test", AccountRole.MEMBER, "Truong Ban Su Kien");
        Member leader2 = createMember("leader2@feveid.test", AccountRole.MEMBER, "Truong Ban Truyen Thong");
        Member an = createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An");
        Member binh = createMember("binh@feveid.test", AccountRole.MEMBER, "Tran Binh");
        Member chi = createMember("chi@feveid.test", AccountRole.MEMBER, "Le Chi");
        Member mover = createMember("mover@feveid.test", AccountRole.MEMBER, "Ho Chuyen Ban");
        Member former = createMember("former@feveid.test", AccountRole.MEMBER, "Do Da Roi");
        createMember("dung@feveid.test", AccountRole.MEMBER, "Vo Dung");
        Member eva = createMember("eva@feveid.test", AccountRole.MEMBER, "Bui Eva");
        eva.setMemberStatus(MemberStatus.DISQUALIFIED);
        memberRepository.save(eva);

        events = createDepartment("Sự kiện");
        media = createDepartment("Truyền thông");
        logistics = createDepartment("Hậu cần");
        join(leader, events, DepartmentPosition.LEADER, null);
        join(an, events, DepartmentPosition.MEMBER, null);
        join(leader2, media, DepartmentPosition.LEADER, null);
        join(binh, media, DepartmentPosition.MEMBER, null);
        join(chi, logistics, DepartmentPosition.MEMBER, null);
        join(mover, events, DepartmentPosition.MEMBER, LocalDate.of(2026, 9, 30));
        join(mover, media, DepartmentPosition.MEMBER, null);
        join(former, events, DepartmentPosition.MEMBER, LocalDate.of(2026, 9, 30));
    }

    // ---------- Ai nhận ----------

    @Test
    void club_reachesEveryoneExceptDisqualified() throws Exception {
        assertEquals(0, unreadCount("dung"));

        send("bcn", clubBody("Họp toàn CLB"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.scope").value("CLUB"))
                .andExpect(jsonPath("$.category").value("GENERAL"))
                .andExpect(jsonPath("$.createdByName").value("Pham BCN"))
                .andExpect(jsonPath("$.recipientCount").value(10))   // 11 người trừ Eva
                .andExpect(jsonPath("$.readCount").value(0));

        assertEquals(1, unreadCount("dung"));
        assertEquals(1, unreadCount("bcn"));   // người đăng cũng là thành viên nên cũng nhận
        assertEquals(0, unreadCount("eva"));   // bị loại thì không nhận
        as(get("/api/notifications/me"), "dung")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Họp toàn CLB"))
                .andExpect(jsonPath("$.content[0].createdByName").value("Pham BCN"))
                .andExpect(jsonPath("$.content[0].departmentNames.length()").value(0))
                .andExpect(jsonPath("$.content[0].read").value(false))
                .andExpect(jsonPath("$.content[0].readAt").doesNotExist());
    }

    @Test
    void twoDepartments_reachOnlyCurrentMembers_withoutDuplicates() throws Exception {
        // Sự kiện: leader, an. Truyền thông: leader2, binh, mover (mover từng ở Sự kiện nhưng đã rời → chỉ tính 1 lần)
        // Hậu cần (chi), former (đã rời), dung, hr, bcn: không nhận
        send("bcn", deptBody("Họp hai ban", events.getId(), media.getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.scope").value("DEPARTMENT"))
                .andExpect(jsonPath("$.departmentNames.length()").value(2))
                .andExpect(jsonPath("$.departmentNames[0]").value("Sự kiện"))
                .andExpect(jsonPath("$.departmentNames[1]").value("Truyền thông"))
                .andExpect(jsonPath("$.recipientCount").value(5));

        for (String got : List.of("leader", "an", "leader2", "binh", "mover")) {
            assertEquals(1, unreadCount(got), got);
        }
        for (String missed : List.of("chi", "former", "dung", "hr", "bcn", "eva")) {
            assertEquals(0, unreadCount(missed), missed);
        }
        as(get("/api/notifications/me"), "binh")
                .andExpect(jsonPath("$.content[0].departmentNames.length()").value(2));
    }

    @Test
    void movedOutOfDepartment_doesNotReceiveItsNotification() throws Exception {
        send("bcn", deptBody("Chỉ ban Sự kiện", events.getId()))
                .andExpect(jsonPath("$.recipientCount").value(2));   // leader, an

        assertEquals(0, unreadCount("mover"));
        assertEquals(0, unreadCount("former"));
    }

    @Test
    void repeatedDepartmentIdInRequest_isCountedOnce() throws Exception {
        send("bcn", deptBody("Gửi trùng id", events.getId(), events.getId()))
                .andExpect(jsonPath("$.departmentNames.length()").value(1))
                .andExpect(jsonPath("$.recipientCount").value(2));
    }

    @Test
    void recipientsAreFixedAtSendTime_laterJoinersDoNotSeeOldNotification() throws Exception {
        send("bcn", deptBody("Thông báo cũ", events.getId())).andExpect(status().isCreated());

        // Dũng vào ban Sự kiện SAU khi thông báo đã gửi
        Member dung = memberRepository.findByAccountEmail("dung@feveid.test").orElseThrow();
        join(dung, events, DepartmentPosition.MEMBER, null);

        assertEquals(0, unreadCount("dung"));
        as(get("/api/notifications/me"), "dung")
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    // ---------- Ai được đăng ----------

    @Test
    void manager_postsToOwnDepartment() throws Exception {
        send("leader", deptBody("Họp ban", events.getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.createdByName").value("Truong Ban Su Kien"))
                .andExpect(jsonPath("$.recipientCount").value(2));
        assertEquals(1, unreadCount("an"));
    }

    @Test
    void manager_cannotPostToOtherDepartmentOrClub() throws Exception {
        send("leader", deptBody("Ban khác", media.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(MANAGER_OWN_DEPARTMENT_ONLY));
        // Ban mình + ban khác: danh sách phải ĐÚNG là [ban của mình]
        send("leader", deptBody("Hai ban", events.getId(), media.getId()))
                .andExpect(status().isForbidden());
        send("leader", clubBody("Toàn CLB"))
                .andExpect(status().isForbidden());
        assertEquals(0, countRows("notifications"));
    }

    @Test
    void regularMemberAndHr_cannotPost() throws Exception {
        send("an", deptBody("Của thành viên", events.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(NOT_ALLOWED_TO_POST));
        send("hr", clubBody("Của HR")).andExpect(status().isForbidden());
        send("hr", deptBody("Của HR", events.getId())).andExpect(status().isForbidden());
        assertEquals(0, countRows("notifications"));
    }

    @Test
    void formerManager_whoWasDemoted_cannotPost() throws Exception {
        // Chức vụ ban là bản ghi đang mở: đóng dòng LEADER thì không còn quyền
        DepartmentMembership row = membershipRepository.findByMemberAccountEmailAndEndDateIsNull("leader@feveid.test")
                .orElseThrow();
        row.setEndDate(LocalDate.of(2026, 10, 1));
        membershipRepository.save(row);

        send("leader", deptBody("Hết quyền", events.getId())).andExpect(status().isForbidden());
    }

    @Test
    void invalidShapes_return400or404() throws Exception {
        send("bcn", """
                {"scope": "PERSONAL", "title": "Cá nhân", "body": "Nội dung"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(PERSONAL_NOT_ALLOWED));
        send("bcn", """
                {"scope": "DEPARTMENT", "departmentIds": [], "title": "Thiếu ban", "body": "Nội dung"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(DEPARTMENT_REQUIRED));
        send("bcn", """
                {"scope": "CLUB", "departmentIds": [%d], "title": "Thừa ban", "body": "Nội dung"}
                """.formatted(events.getId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(CLUB_WITHOUT_DEPARTMENTS));
        send("bcn", deptBody("Ban không có", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(DEPARTMENT_NOT_FOUND));
        send("bcn", """
                {"scope": "CLUB", "title": "   ", "body": "Nội dung"}
                """).andExpect(status().isBadRequest());
        assertEquals(0, countRows("notifications"));
    }

    @Test
    void link_mustBeInternalPath() throws Exception {
        for (String bad : List.of("https://evil.example", "//evil.example", "javascript:alert(1)", "app/events/5")) {
            send("bcn", """
                    {"scope": "CLUB", "title": "Link xấu", "body": "Nội dung", "link": "%s"}
                    """.formatted(bad)).andExpect(status().isBadRequest());
        }
        send("bcn", """
                {"scope": "CLUB", "title": "Link tốt", "body": "Nội dung", "link": "/app/events/5", "important": true}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.link").value("/app/events/5"))
                .andExpect(jsonPath("$.important").value(true));
        // Ô để trống ở form → chuỗi rỗng → coi như không có
        send("bcn", """
                {"scope": "CLUB", "title": "Không link", "body": "Nội dung", "link": ""}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.link").doesNotExist())
                .andExpect(jsonPath("$.important").value(false));
    }

    // ---------- Đọc / chưa đọc ----------

    @Test
    void markReadUnreadAndReadAll() throws Exception {
        long first = idOf(send("bcn", clubBody("Một")));
        long second = idOf(send("bcn", clubBody("Hai")));
        send("bcn", clubBody("Ba"));
        assertEquals(3, unreadCount("an"));

        // Đọc một cái
        as(patch("/api/notifications/" + first + "/read").contentType(MediaType.APPLICATION_JSON)
                .content("{\"read\": true}"), "an")
                .andExpect(status().isNoContent());
        assertEquals(2, unreadCount("an"));
        as(get("/api/notifications/me"), "an")
                .andExpect(jsonPath("$.content[2].title").value("Một"))
                .andExpect(jsonPath("$.content[2].read").value(true))
                .andExpect(jsonPath("$.content[2].readAt").exists());

        // Bỏ đọc
        as(patch("/api/notifications/" + first + "/read").contentType(MediaType.APPLICATION_JSON)
                .content("{\"read\": false}"), "an")
                .andExpect(status().isNoContent());
        assertEquals(3, unreadCount("an"));

        // Đọc hết: chỉ của an, người khác không bị ảnh hưởng
        as(post("/api/notifications/me/read-all"), "an").andExpect(status().isNoContent());
        assertEquals(0, unreadCount("an"));
        assertEquals(3, unreadCount("binh"));

        // Đánh dấu lại "đã đọc" giữ nguyên số đếm
        as(patch("/api/notifications/" + second + "/read").contentType(MediaType.APPLICATION_JSON)
                .content("{\"read\": true}"), "an")
                .andExpect(status().isNoContent());
        assertEquals(0, unreadCount("an"));
    }

    @Test
    void markingSomeoneElsesOrMissingNotification_returns404NotForbidden() throws Exception {
        // Thông báo ban Sự kiện: binh (ban Truyền thông) không nhận
        long id = idOf(send("bcn", deptBody("Riêng ban Sự kiện", events.getId())));

        as(patch("/api/notifications/" + id + "/read").contentType(MediaType.APPLICATION_JSON)
                .content("{\"read\": true}"), "binh")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(NOTIFICATION_NOT_FOUND));
        // Id không tồn tại: cùng kết quả → người ngoài không phân biệt được "có nhưng không phải của mình"
        as(patch("/api/notifications/999999/read").contentType(MediaType.APPLICATION_JSON)
                .content("{\"read\": true}"), "binh")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(NOTIFICATION_NOT_FOUND));
        // Thiếu trường read → 400
        as(patch("/api/notifications/" + id + "/read").contentType(MediaType.APPLICATION_JSON)
                .content("{}"), "an")
                .andExpect(status().isBadRequest());
    }

    @Test
    void unreadFilterAndPagination() throws Exception {
        long[] ids = new long[5];
        for (int i = 0; i < 5; i++) {
            ids[i] = idOf(send("bcn", clubBody("Tin " + (i + 1))));
        }
        // an đọc Tin 1 và Tin 4
        for (int i : new int[]{0, 3}) {
            as(patch("/api/notifications/" + ids[i] + "/read").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"read\": true}"), "an").andExpect(status().isNoContent());
        }

        // Chưa đọc: Tin 5, 3, 2 (mới nhất trước)
        as(get("/api/notifications/me?unread=true"), "an")
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content.length()").value(3))
                .andExpect(jsonPath("$.content[0].title").value("Tin 5"))
                .andExpect(jsonPath("$.content[1].title").value("Tin 3"))
                .andExpect(jsonPath("$.content[2].title").value("Tin 2"));
        // unread=false = tất cả
        as(get("/api/notifications/me?unread=false"), "an")
                .andExpect(jsonPath("$.totalElements").value(5));

        // Phân trang 2 một trang: 5 → 3 trang (2, 2, 1)
        as(get("/api/notifications/me?page=0&size=2"), "an")
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].title").value("Tin 5"))
                .andExpect(jsonPath("$.content[1].title").value("Tin 4"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));
        as(get("/api/notifications/me?page=2&size=2"), "an")
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Tin 1"));
        as(get("/api/notifications/me?page=3&size=2"), "an")
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(5));
        // size quá lớn / page âm bị kẹp về giới hạn thay vì lỗi
        as(get("/api/notifications/me?page=-1&size=100000"), "an")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(100));
    }

    // ---------- Sửa / xóa ----------

    @Test
    void author_updatesOwnNotification_recipientsStay() throws Exception {
        long id = idOf(send("leader", deptBody("Họp ban lúc 7h", events.getId())));
        as(patch("/api/notifications/" + id + "/read").contentType(MediaType.APPLICATION_JSON)
                .content("{\"read\": true}"), "an").andExpect(status().isNoContent());

        as(put("/api/notifications/" + id).contentType(MediaType.APPLICATION_JSON).content("""
                {"title": "Họp ban lúc 8h", "body": "Dời giờ", "link": "/app/events/1", "important": true}
                """), "leader")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Họp ban lúc 8h"))
                .andExpect(jsonPath("$.body").value("Dời giờ"))
                .andExpect(jsonPath("$.link").value("/app/events/1"))
                .andExpect(jsonPath("$.important").value(true))
                .andExpect(jsonPath("$.scope").value("DEPARTMENT"))
                .andExpect(jsonPath("$.recipientCount").value(2))
                .andExpect(jsonPath("$.readCount").value(1));   // an đã đọc bản cũ, trạng thái đọc giữ nguyên
        as(get("/api/notifications/me"), "an")
                .andExpect(jsonPath("$.content[0].title").value("Họp ban lúc 8h"));
    }

    @Test
    void otherManager_cannotUpdateOrDelete_butPresidentCan() throws Exception {
        long id = idOf(send("leader", deptBody("Của Trưởng ban Sự kiện", events.getId())));
        String update = "{\"title\": \"Sửa\", \"body\": \"Nội dung mới\", \"important\": false}";

        as(put("/api/notifications/" + id).contentType(MediaType.APPLICATION_JSON).content(update), "leader2")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(NOT_YOUR_NOTIFICATION));
        as(delete("/api/notifications/" + id), "leader2").andExpect(status().isForbidden());
        assertEquals(1, countRows("notifications"));

        // PRESIDENT sửa/xóa được thông báo của người đăng
        as(put("/api/notifications/" + id).contentType(MediaType.APPLICATION_JSON).content(update), "bcn")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Sửa"))
                .andExpect(jsonPath("$.createdByName").value("Truong Ban Su Kien"));
        as(delete("/api/notifications/" + id), "bcn").andExpect(status().isNoContent());
        assertEquals(0, countRows("notifications"));
    }

    @Test
    void delete_removesItFromEveryInbox() throws Exception {
        long id = idOf(send("bcn", clubBody("Sẽ bị xóa")));
        send("bcn", clubBody("Giữ lại"));
        assertEquals(2, unreadCount("an"));

        as(delete("/api/notifications/" + id), "bcn").andExpect(status().isNoContent());

        assertEquals(1, unreadCount("an"));
        assertEquals(10, countRows("notification_recipients"));   // chỉ còn 10 dòng của thông báo "Giữ lại"
        as(get("/api/notifications/me"), "an")
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Giữ lại"));
        // Xóa lần hai → 404
        as(delete("/api/notifications/" + id), "bcn").andExpect(status().isNotFound());
    }

    @Test
    void regularMember_cannotUpdateOrDelete() throws Exception {
        long id = idOf(send("bcn", clubBody("Của BCN")));
        String update = "{\"title\": \"Sửa\", \"body\": \"Nội dung mới\"}";

        as(put("/api/notifications/" + id).contentType(MediaType.APPLICATION_JSON).content(update), "an")
                .andExpect(status().isForbidden());
        as(delete("/api/notifications/" + id), "an").andExpect(status().isForbidden());
        as(put("/api/notifications/" + id).contentType(MediaType.APPLICATION_JSON).content(update), "hr")
                .andExpect(status().isForbidden());
        assertEquals(1, countRows("notifications"));
    }

    @Test
    void systemNotification_cannotBeUpdatedOrDeleted_evenByPresident() throws Exception {
        Member an = memberRepository.findByAccountEmail("an@feveid.test").orElseThrow();
        notificationService.notifyMembers(List.of(an.getId()), NotificationCategory.POINTS,
                "Bạn được cộng điểm", "+4 điểm tổ chức", "/app/points", false);
        long id = jdbcTemplate.queryForObject("SELECT id FROM notifications", Long.class);

        as(put("/api/notifications/" + id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\": \"Sửa\", \"body\": \"Nội dung mới\"}"), "bcn")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(SYSTEM_NOTIFICATION_READONLY));
        as(delete("/api/notifications/" + id), "bcn")
                .andExpect(status().isConflict());
        assertEquals(1, countRows("notifications"));
    }

    // ---------- Thông báo cá nhân do hệ thống gửi ----------

    @Test
    void notifyMembers_createsOnePersonalNotificationForEachRecipient() throws Exception {
        Member an = memberRepository.findByAccountEmail("an@feveid.test").orElseThrow();
        Member binh = memberRepository.findByAccountEmail("binh@feveid.test").orElseThrow();

        // Id trùng và id không tồn tại bị bỏ qua
        notificationService.notifyMembers(List.of(an.getId(), binh.getId(), an.getId(), 999999L),
                NotificationCategory.SHOP, "Quà đã sẵn sàng", "Đến nhận quà", "/app/shop", true);

        assertEquals(1, countRows("notifications"));
        assertEquals(2, countRows("notification_recipients"));
        as(get("/api/notifications/me"), "an")
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].scope").value("PERSONAL"))
                .andExpect(jsonPath("$.content[0].category").value("SHOP"))
                .andExpect(jsonPath("$.content[0].createdByName").doesNotExist())
                .andExpect(jsonPath("$.content[0].important").value(true))
                .andExpect(jsonPath("$.content[0].link").value("/app/shop"));
        assertEquals(1, unreadCount("binh"));
        assertEquals(0, unreadCount("chi"));
    }

    @Test
    void notifyMembers_withEmptyOrUnknownList_createsNothing() {
        notificationService.notifyMembers(List.of(), NotificationCategory.GENERAL, "Rỗng", "Không ai", null, false);
        notificationService.notifyMembers(null, NotificationCategory.GENERAL, "Null", "Không ai", null, false);
        notificationService.notifyMembers(List.of(999998L, 999999L), NotificationCategory.GENERAL,
                "Không tồn tại", "Không ai", null, false);

        assertEquals(0, countRows("notifications"));
        assertEquals(0, countRows("notification_recipients"));
    }

    // ---------- Đã gửi ----------

    @Test
    void sent_showsOwnCountsAndHidesSystemNotifications() throws Exception {
        send("leader", deptBody("Của Trưởng ban", events.getId())).andExpect(status().isCreated());
        send("bcn", clubBody("Của BCN"));
        Member an = memberRepository.findByAccountEmail("an@feveid.test").orElseThrow();
        notificationService.notifyMembers(List.of(an.getId()), NotificationCategory.POINTS, "Hệ thống", "Nội dung", null, false);
        // an đọc thông báo của Trưởng ban
        as(post("/api/notifications/me/read-all"), "an").andExpect(status().isNoContent());

        // Trưởng ban chỉ thấy cái của mình
        as(get("/api/notifications/sent"), "leader")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Của Trưởng ban"))
                .andExpect(jsonPath("$[0].departmentNames[0]").value("Sự kiện"))
                .andExpect(jsonPath("$[0].recipientCount").value(2))
                .andExpect(jsonPath("$[0].readCount").value(1));
        // BCN thấy cả hai thông báo của người đăng (mới nhất trước), không thấy thông báo hệ thống
        as(get("/api/notifications/sent"), "bcn")
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("Của BCN"))
                .andExpect(jsonPath("$[0].recipientCount").value(10))
                .andExpect(jsonPath("$[0].readCount").value(1))
                .andExpect(jsonPath("$[1].title").value("Của Trưởng ban"));
        // Thành viên thường, HR: không phải người đăng
        as(get("/api/notifications/sent"), "an").andExpect(status().isForbidden());
        as(get("/api/notifications/sent"), "hr").andExpect(status().isForbidden());
    }

    // ---------- Chưa đăng nhập ----------

    @Test
    void notLoggedIn_returns401() throws Exception {
        mockMvc.perform(get("/api/notifications/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/notifications/me/unread-count")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/notifications/me/read-all")).andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/notifications/1/read").contentType(MediaType.APPLICATION_JSON)
                .content("{\"read\": true}")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/notifications").contentType(MediaType.APPLICATION_JSON)
                .content(clubBody("Ẩn danh"))).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/notifications/1").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\": \"a\", \"body\": \"b\"}")).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/notifications/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/notifications/sent")).andExpect(status().isUnauthorized());
    }

    // ---------- helpers ----------

    private static String clubBody(String title) {
        return """
                {"scope": "CLUB", "title": "%s", "body": "Nội dung"}
                """.formatted(title);
    }

    private static String deptBody(String title, Long... departmentIds) {
        String ids = String.join(",", java.util.Arrays.stream(departmentIds).map(String::valueOf).toList());
        return """
                {"scope": "DEPARTMENT", "departmentIds": [%s], "title": "%s", "body": "Nội dung"}
                """.formatted(ids, title);
    }

    private ResultActions send(String who, String json) throws Exception {
        return as(post("/api/notifications").contentType(MediaType.APPLICATION_JSON).content(json), who);
    }

    private long idOf(ResultActions result) throws Exception {
        String body = result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private long unreadCount(String who) throws Exception {
        String body = as(get("/api/notifications/me/unread-count"), who)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.count")).longValue();
    }

    private long countRows(String table) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
    }

    // who = phần trước @ của email; đăng nhập một lần cho mỗi người trong mỗi test
    private ResultActions as(MockHttpServletRequestBuilder request, String who) throws Exception {
        String token = tokens.get(who);
        if (token == null) {
            token = tokenOf(who + "@feveid.test");
            tokens.put(who, token);
        }
        return mockMvc.perform(request.header("Authorization", "Bearer " + token));
    }

    private void join(Member member, Department department, DepartmentPosition position, LocalDate endDate) {
        membershipRepository.save(DepartmentMembership.builder()
                .member(member).department(department).position(position)
                .startDate(LocalDate.of(2026, 9, 1)).endDate(endDate).build());
    }
}
