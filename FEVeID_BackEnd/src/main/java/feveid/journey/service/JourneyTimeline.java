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

        // TODO 1. Mốc gia nhập CLB: TimelineItem.joined(joinedAt)

        // TODO 2. Mỗi DepartmentStint: luôn có mốc vào ban (TimelineItem.departmentJoined).
        //    Chỉ khi stint.endDate() khác null (đã rời) mới thêm mốc rời (TimelineItem.departmentLeft)

        // TODO 3. Mỗi ChangeEntry: BỎ QUA nếu fromValue() == null (giá trị ban đầu lúc tạo tài khoản, đã có mốc
        //    gia nhập rồi). Còn lại: TimelineItem.changed(change, ngày), ngày = vnDate(change.changedAt())

        // TODO 4. Mỗi EventEntry: TimelineItem.event(event, vnDate(event.endedAt()))

        // TODO 5. Sắp xếp: ngày tăng dần; CÙNG NGÀY thì theo kind (thứ tự khai báo trong TimelineKind).
        //    Gợi ý: items.sort(Comparator.comparing(...).thenComparing(...)); method reference TimelineItem::date

        // Xong 5 bước thì xóa dòng throw và return items
        throw new UnsupportedOperationException("TODO 16.2: JourneyTimeline.build");
    }

    // Instant là một mốc thời gian chung toàn cầu; "ngày" thì phụ thuộc múi giờ:
    // 2026-09-30T18:00:00Z là 01/10 ở Việt Nam (UTC+7) nhưng vẫn 30/09 theo UTC
    private static LocalDate vnDate(Instant instant) {
        return instant.atZone(TimeConfig.CLUB_ZONE).toLocalDate();
    }
}
