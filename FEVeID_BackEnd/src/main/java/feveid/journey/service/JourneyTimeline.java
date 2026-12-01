package feveid.journey.service;

import feveid.common.config.TimeConfig;
import feveid.journey.dto.JourneyResponse.ChangeEntry;
import feveid.journey.dto.JourneyResponse.DepartmentStint;
import feveid.journey.dto.JourneyResponse.EventEntry;
import feveid.journey.dto.TimelineItem;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// Gộp 4 nguồn dữ liệu thành một timeline (Bài 16.2). Hàm THUẦN: không đọc DB, không Spring, cùng input
// luôn ra cùng output → test bằng JUnit thường, chạy trong vài mili giây (JourneyTimelineTest)
public final class JourneyTimeline {

    private JourneyTimeline() {
    }

    // LÕI 16.2 – CHỦ DỰ ÁN TỰ VIẾT. Chạy JourneyTimelineTest (8 test, không cần Docker) tới khi xanh hết,
    // rồi JourneyTest (5 test API) cũng sẽ xanh theo
    public static List<TimelineItem> build(LocalDate joinedAt,
                                           List<DepartmentStint> departments,
                                           List<ChangeEntry> changes,
                                           List<EventEntry> events) {
        List<TimelineItem> items = new ArrayList<>();
        // 1. Gia nhập CLB
        items.add(TimelineItem.joined(joinedAt));
        // 2. Mỗi lần ở một ban: luôn có cột mốc vào; đã rời (endDate có giá trị) thì thêm mốc rời
        for(DepartmentStint stint : departments) {
            items.add(TimelineItem.departmentJoined(stint));
            if(stint.endDate() != null){
                items.add(TimelineItem.departmentLeft(stint));
            }
        }
        // 3. Đổi vai trò / trạng thái. fromValue null = giá trị ban đầu lúc tạo tài khoản -> JOINED đã thay, bỏ qua
        for(ChangeEntry change : changes) {
            if(change.fromValue() != null){
                items.add(TimelineItem.changed(change, vnDate(change.changedAt())));
            }
        }
        // 4. Sự kiện đã tham gia
        for(EventEntry event : events) {
            items.add(TimelineItem.event(event, vnDate(event.endedAt())));
        }
        // 5. Cũ nhất trước, cùng ngày thì theo thứ tự khai báo của TimeLineKind
        items.sort(Comparator.comparing(TimelineItem::date).thenComparing((TimelineItem::kind)));
        return items;
    }

    // Instant là một mốc thời gian chung toàn cầu; "ngày" thì phụ thuộc múi giờ:
    // 2026-09-30T18:00:00Z là 01/10 ở Việt Nam (UTC+7) nhưng vẫn 30/09 theo UTC
    private static LocalDate vnDate(Instant instant) {
        return instant.atZone(TimeConfig.CLUB_ZONE).toLocalDate();
    }
}
