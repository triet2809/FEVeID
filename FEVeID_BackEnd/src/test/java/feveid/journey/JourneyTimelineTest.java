package feveid.journey;

import feveid.department.enums.DepartmentPosition;
import feveid.journey.dto.JourneyResponse.ChangeEntry;
import feveid.journey.dto.JourneyResponse.DepartmentStint;
import feveid.journey.dto.JourneyResponse.EventEntry;
import feveid.journey.dto.TimelineItem;
import feveid.journey.service.JourneyTimeline;
import feveid.member.enums.MemberChangeType;
import feveid.point.enums.PointTransactionType;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static feveid.journey.enums.TimelineKind.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

// Lõi gộp timeline (Bài 16.2). JUnit thường: KHÔNG có @SpringBootTest, không Docker, chạy trong vài mili giây.
// Được vậy vì JourneyTimeline.build là hàm thuần (chỉ nhận dữ liệu, trả dữ liệu)
class JourneyTimelineTest {

    private static final LocalDate JOINED_AT = LocalDate.of(2026, 9, 5);

    @Test
    void onlyJoined_givesOneItem() {
        List<TimelineItem> timeline = JourneyTimeline.build(JOINED_AT, List.of(), List.of(), List.of());

        assertThat(timeline).extracting(TimelineItem::kind, TimelineItem::date)
                .containsExactly(tuple(JOINED, JOINED_AT));
    }

    @Test
    void currentDepartment_hasJoinedItemButNoLeftItem() {
        DepartmentStint media = stint("Truyền thông", DepartmentPosition.MEMBER, "2026-09-10", null);

        List<TimelineItem> timeline = JourneyTimeline.build(JOINED_AT, List.of(media), List.of(), List.of());

        assertThat(timeline).extracting(TimelineItem::kind).containsExactly(JOINED, DEPARTMENT_JOINED);
        assertThat(timeline.get(1).departmentName()).isEqualTo("Truyền thông");
        assertThat(timeline.get(1).position()).isEqualTo(DepartmentPosition.MEMBER);
        assertThat(timeline.get(1).date()).isEqualTo(LocalDate.of(2026, 9, 10));
    }

    @Test
    void closedDepartment_hasJoinedAndLeftItems() {
        DepartmentStint media = stint("Truyền thông", DepartmentPosition.MEMBER, "2026-09-10", "2026-11-20");

        List<TimelineItem> timeline = JourneyTimeline.build(JOINED_AT, List.of(media), List.of(), List.of());

        assertThat(timeline).extracting(TimelineItem::kind, TimelineItem::date).containsExactly(
                tuple(JOINED, JOINED_AT),
                tuple(DEPARTMENT_JOINED, LocalDate.of(2026, 9, 10)),
                tuple(DEPARTMENT_LEFT, LocalDate.of(2026, 11, 20)));
    }

    @Test
    void transferOnTheSameDay_leftComesBeforeJoined() {
        // Đưa vào theo thứ tự "ngược" để chắc chắn kết quả do sắp xếp mà ra, không phải do may
        DepartmentStint events = stint("Sự kiện", DepartmentPosition.VICE_LEADER, "2026-10-01", null);
        DepartmentStint media = stint("Truyền thông", DepartmentPosition.MEMBER, "2026-09-10", "2026-10-01");

        List<TimelineItem> timeline = JourneyTimeline.build(JOINED_AT, List.of(events, media), List.of(), List.of());

        assertThat(timeline).extracting(TimelineItem::kind, TimelineItem::departmentName).containsExactly(
                tuple(JOINED, null),
                tuple(DEPARTMENT_JOINED, "Truyền thông"),
                tuple(DEPARTMENT_LEFT, "Truyền thông"),   // 01/10: rời ban cũ trước...
                tuple(DEPARTMENT_JOINED, "Sự kiện"));     // ...rồi mới vào ban mới
    }

    @Test
    void joinedAndLeftTheSameDepartmentOnTheSameDay_joinedComesFirst() {
        // Tìm ra khi bấm thử 16.3: HR gán nhầm ban rồi chuyển ngay trong ngày → từng hiện "rời" trước "vào"
        DepartmentStint wrong = stint("Truyền thông", DepartmentPosition.MEMBER, "2026-10-01", "2026-10-01");
        DepartmentStint fixed = stint("Sự kiện", DepartmentPosition.VICE_LEADER, "2026-10-01", null);

        List<TimelineItem> timeline = JourneyTimeline.build(JOINED_AT, List.of(fixed, wrong), List.of(), List.of());

        assertThat(timeline).extracting(TimelineItem::kind, TimelineItem::departmentName).containsExactly(
                tuple(JOINED, null),
                tuple(DEPARTMENT_JOINED, "Truyền thông"),
                tuple(DEPARTMENT_LEFT, "Truyền thông"),
                tuple(DEPARTMENT_JOINED, "Sự kiện"));
    }

    @Test
    void severalTransfersInOneDay_followRealOrder() {
        // A (từ 10/09) → X (chỉ trong ngày 01/10) → B (từ 01/10): rời A, vào X, rời X, vào B
        DepartmentStint a = stint("A", DepartmentPosition.MEMBER, "2026-09-10", "2026-10-01");
        DepartmentStint x = stint("X", DepartmentPosition.MEMBER, "2026-10-01", "2026-10-01");
        DepartmentStint b = stint("B", DepartmentPosition.LEADER, "2026-10-01", null);

        List<TimelineItem> timeline = JourneyTimeline.build(JOINED_AT, List.of(b, x, a), List.of(), List.of());

        assertThat(timeline).extracting(TimelineItem::kind, TimelineItem::departmentName).containsExactly(
                tuple(JOINED, null),
                tuple(DEPARTMENT_JOINED, "A"),
                tuple(DEPARTMENT_LEFT, "A"),
                tuple(DEPARTMENT_JOINED, "X"),
                tuple(DEPARTMENT_LEFT, "X"),
                tuple(DEPARTMENT_JOINED, "B"));
    }

    @Test
    void initialValues_areSkipped_realChangesAreKept() {
        List<ChangeEntry> changes = List.of(
                change(MemberChangeType.ROLE, null, "MEMBER", "2026-09-05T02:00:00Z"),   // lúc tạo tài khoản
                change(MemberChangeType.STATUS, null, "CTV", "2026-09-05T02:00:00Z"),    // lúc tạo tài khoản
                change(MemberChangeType.STATUS, "CTV", "ACTIVE", "2026-10-15T03:00:00Z"),
                change(MemberChangeType.ROLE, "MEMBER", "HR", "2026-11-02T03:00:00Z"));

        List<TimelineItem> timeline = JourneyTimeline.build(JOINED_AT, List.of(), changes, List.of());

        assertThat(timeline).extracting(TimelineItem::kind, TimelineItem::fromValue, TimelineItem::toValue)
                .containsExactly(
                        tuple(JOINED, null, null),
                        tuple(STATUS_CHANGED, "CTV", "ACTIVE"),
                        tuple(ROLE_CHANGED, "MEMBER", "HR"));
    }

    @Test
    void changeDate_usesVietnamTime_notUtc() {
        // 18:00 UTC ngày 30/09 = 01:00 sáng 01/10 ở Việt Nam
        ChangeEntry lateNight = change(MemberChangeType.STATUS, "CTV", "ACTIVE", "2026-09-30T18:00:00Z");

        List<TimelineItem> timeline = JourneyTimeline.build(JOINED_AT, List.of(), List.of(lateNight), List.of());

        assertThat(timeline.get(1).date()).isEqualTo(LocalDate.of(2026, 10, 1));
    }

    @Test
    void event_usesVietnamDateOfEnd_andKeepsRoleAndPoints() {
        EventEntry concert = new EventEntry(7L, "Đêm nhạc", PointTransactionType.ORGANIZE, 4, "Fall 2026",
                Instant.parse("2026-11-14T17:30:00Z"));  // 00:30 ngày 15/11 giờ VN

        List<TimelineItem> timeline = JourneyTimeline.build(JOINED_AT, List.of(), List.of(), List.of(concert));

        TimelineItem item = timeline.get(1);
        assertThat(item.kind()).isEqualTo(EVENT);
        assertThat(item.date()).isEqualTo(LocalDate.of(2026, 11, 15));
        assertThat(item.eventId()).isEqualTo(7L);
        assertThat(item.eventName()).isEqualTo("Đêm nhạc");
        assertThat(item.eventRole()).isEqualTo(PointTransactionType.ORGANIZE);
        assertThat(item.points()).isEqualTo(4);
    }

    @Test
    void mixedSources_sortedByDate_thenByKindOrderOnTheSameDay() {
        LocalDate day = LocalDate.of(2026, 10, 1);
        // Cùng ngày 01/10 (giờ VN): có đủ mọi loại, đưa vào lộn xộn
        List<EventEntry> events = List.of(
                new EventEntry(1L, "Hội thao", PointTransactionType.ATTEND, 1, "Fall 2026",
                        Instant.parse("2026-10-01T10:00:00Z")),
                new EventEntry(2L, "Workshop", PointTransactionType.SUPPORT, 2, "Fall 2026",
                        Instant.parse("2026-09-20T10:00:00Z")));
        List<ChangeEntry> changes = List.of(
                change(MemberChangeType.ROLE, "MEMBER", "PRESIDENT", "2026-10-01T09:00:00Z"),
                change(MemberChangeType.STATUS, "CTV", "ACTIVE", "2026-10-01T01:00:00Z"));
        List<DepartmentStint> departments = List.of(
                stint("Sự kiện", DepartmentPosition.LEADER, "2026-10-01", null),
                stint("Truyền thông", DepartmentPosition.MEMBER, "2026-09-10", "2026-10-01"));

        List<TimelineItem> timeline = JourneyTimeline.build(JOINED_AT, departments, changes, events);

        assertThat(timeline).extracting(TimelineItem::kind, TimelineItem::date).containsExactly(
                tuple(JOINED, JOINED_AT),
                tuple(DEPARTMENT_JOINED, LocalDate.of(2026, 9, 10)),
                tuple(EVENT, LocalDate.of(2026, 9, 20)),
                // ngày 01/10: theo thứ tự khai báo của TimelineKind
                tuple(STATUS_CHANGED, day),
                tuple(ROLE_CHANGED, day),
                tuple(DEPARTMENT_LEFT, day),
                tuple(DEPARTMENT_JOINED, day),
                tuple(EVENT, day));
    }

    private static DepartmentStint stint(String name, DepartmentPosition position, String start, String end) {
        return new DepartmentStint(1L, name, position, LocalDate.parse(start), end == null ? null : LocalDate.parse(end));
    }

    private static ChangeEntry change(MemberChangeType type, String from, String to, String at) {
        return new ChangeEntry(type, from, to, Instant.parse(at), "Le Thi HR");
    }
}
