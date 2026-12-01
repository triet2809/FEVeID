package feveid.notification.service.impl;

import feveid.account.enums.AccountRole;
import feveid.common.exception.BadRequestException;
import feveid.common.exception.ConflictException;
import feveid.common.exception.ForbiddenException;
import feveid.common.exception.NotFoundException;
import feveid.department.entity.Department;
import feveid.department.repository.DepartmentMembershipRepository;
import feveid.department.repository.DepartmentRepository;
import feveid.member.entity.Member;
import feveid.member.repository.MemberRepository;
import feveid.notification.dto.CreateNotificationRequest;
import feveid.notification.dto.NotificationPageResponse;
import feveid.notification.dto.NotificationResponse;
import feveid.notification.dto.SentNotificationResponse;
import feveid.notification.dto.UnreadCountResponse;
import feveid.notification.dto.UpdateNotificationRequest;
import feveid.notification.email.ImportantNotificationCreatedEvent;
import feveid.notification.entity.Notification;
import feveid.notification.entity.NotificationRecipient;
import feveid.notification.entity.NotificationRecipientId;
import feveid.notification.enums.NotificationCategory;
import feveid.notification.enums.NotificationScope;
import feveid.notification.repository.NotificationRecipientRepository;
import feveid.notification.repository.NotificationRecipientRepository.CountRow;
import feveid.notification.repository.NotificationRepository;
import feveid.notification.repository.NotificationRepository.DepartmentNameRow;
import feveid.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    // Thông báo lỗi dùng chung với test (NotificationTest)
    public static final String MEMBER_NOT_FOUND = "Không tìm thấy thành viên";
    public static final String NOTIFICATION_NOT_FOUND = "Không tìm thấy thông báo";
    public static final String DEPARTMENT_NOT_FOUND = "Không tìm thấy ban";
    public static final String NOT_ALLOWED_TO_POST = "Chỉ Ban Chủ nhiệm hoặc Trưởng/Phó ban mới đăng được thông báo";
    public static final String MANAGER_OWN_DEPARTMENT_ONLY = "Trưởng/Phó ban chỉ đăng được thông báo cho ban của mình";
    public static final String PERSONAL_NOT_ALLOWED = "Thông báo cá nhân do hệ thống gửi, không đăng thủ công được";
    public static final String CLUB_WITHOUT_DEPARTMENTS = "Thông báo toàn CLB không chọn ban";
    public static final String DEPARTMENT_REQUIRED = "Chọn ít nhất một ban";
    public static final String SYSTEM_NOTIFICATION_READONLY = "Thông báo do hệ thống gửi, không sửa hoặc xóa được";
    public static final String NOT_YOUR_NOTIFICATION = "Chỉ sửa hoặc xóa được thông báo do chính bạn đăng";

    static final int MAX_PAGE_SIZE = 100;

    private final NotificationRepository notificationRepository;
    private final NotificationRecipientRepository recipientRepository;
    private final MemberRepository memberRepository;
    private final DepartmentRepository departmentRepository;
    private final DepartmentMembershipRepository membershipRepository;
    private final Clock clock;
    private final ApplicationEventPublisher eventPublisher;

    // Người đăng: BCN (đăng được mọi nơi) hoặc Trưởng/Phó ban (chỉ ban mình). managedDepartmentId = null nếu không
    // phải Trưởng/Phó ban. "Là Trưởng/Phó ban" là chức vụ trong ban chứ không phải role toàn CLB nên không dùng @PreAuthorize
    private record Poster(Member member, boolean president, Long managedDepartmentId) {
    }

    // ---------- Hộp thư của mình ----------

    @Override
    @Transactional(readOnly = true)
    public NotificationPageResponse getMyNotifications(String email, boolean unreadOnly, int page, int size) {
        Member me = findMember(email);
        PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE));
        Page<NotificationRecipient> result = unreadOnly
                ? recipientRepository.findUnreadInbox(me.getId(), pageRequest)
                : recipientRepository.findInbox(me.getId(), pageRequest);

        Map<Long, List<String>> departmentNames = departmentNamesOf(result.getContent().stream()
                .map(r -> r.getNotification().getId())
                .toList());
        List<NotificationResponse> content = result.getContent().stream()
                .map(r -> NotificationResponse.from(r, departmentNames.getOrDefault(r.getNotification().getId(), List.of())))
                .toList();
        return new NotificationPageResponse(content, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Override
    @Transactional(readOnly = true)
    public UnreadCountResponse getMyUnreadCount(String email) {
        Member me = findMember(email);
        return new UnreadCountResponse(recipientRepository.countByIdMemberIdAndReadAtIsNull(me.getId()));
    }

    @Override
    @Transactional
    public void markRead(String email, Long notificationId, boolean read) {
        Member me = findMember(email);
        // Khóa ghép gồm cả member_id của MÌNH: thông báo không gửi cho mình thì không có dòng nào → 404 như không tồn tại
        NotificationRecipient recipient = recipientRepository
                .findById(new NotificationRecipientId(notificationId, me.getId()))
                .orElseThrow(() -> new NotFoundException(NOTIFICATION_NOT_FOUND));
        if (!read) {
            recipient.setReadAt(null);
        } else if (recipient.getReadAt() == null) {
            // Đã đọc rồi mà đánh dấu lại thì giữ giờ đọc đầu tiên
            recipient.setReadAt(Instant.now(clock));
        }
    }

    @Override
    @Transactional
    public void markAllRead(String email) {
        Member me = findMember(email);
        recipientRepository.markAllRead(me.getId(), Instant.now(clock));
    }

    // ---------- Người đăng ----------

    @Override
    @Transactional
    public SentNotificationResponse create(String email, CreateNotificationRequest request) {
        Poster poster = requirePoster(email);
        NotificationScope scope = request.scope();
        List<Long> departmentIds = request.departmentIds();

        // Kiểm tra hình dạng yêu cầu (400) trước, rồi mới tới quyền theo phạm vi (403)
        if (scope == NotificationScope.PERSONAL) {
            throw new BadRequestException(PERSONAL_NOT_ALLOWED);
        }
        if (scope == NotificationScope.CLUB && !departmentIds.isEmpty()) {
            throw new BadRequestException(CLUB_WITHOUT_DEPARTMENTS);
        }
        if (scope == NotificationScope.DEPARTMENT && departmentIds.isEmpty()) {
            throw new BadRequestException(DEPARTMENT_REQUIRED);
        }

        // Trưởng/Phó ban: danh sách ban phải ĐÚNG là [ban của mình]. Kiểm tra theo id người gọi lấy từ DB,
        // không tin gì từ body ngoài danh sách cần so sánh
        if (!poster.president()
                && (scope != NotificationScope.DEPARTMENT || !departmentIds.equals(List.of(poster.managedDepartmentId())))) {
            throw new ForbiddenException(MANAGER_OWN_DEPARTMENT_ONLY);
        }

        List<Department> departments = scope == NotificationScope.DEPARTMENT
                ? departmentRepository.findAllById(departmentIds)
                : List.of();
        if (departments.size() != departmentIds.size()) {
            throw new NotFoundException(DEPARTMENT_NOT_FOUND);
        }

        Notification notification = notificationRepository.save(Notification.builder()
                .scope(scope)
                .category(NotificationCategory.GENERAL)
                .title(request.title())
                .body(request.body())
                .link(request.link())
                .important(request.important())
                .createdBy(poster.member())
                .departments(new HashSet<>(departments))
                .build());

        // Chốt người nhận NGAY BÂY GIỜ bằng một câu INSERT ... SELECT; sau này ai vào/rời ban cũng không đổi
        if (scope == NotificationScope.CLUB) {
            recipientRepository.insertForClub(notification.getId());
        } else {
            recipientRepository.insertForDepartments(notification.getId(), departmentIds);
        }
        announceIfImportant(notification);
        return toSent(List.of(notification)).get(0);
    }

    @Override
    @Transactional
    public SentNotificationResponse update(String email, Long notificationId, UpdateNotificationRequest request) {
        Poster poster = requirePoster(email);
        Notification notification = requireEditable(poster, notificationId);
        notification.setTitle(request.title());
        notification.setBody(request.body());
        notification.setLink(request.link());
        notification.setImportant(request.important());
        // Ghi xuống DB ngay để updatedAt (@UpdateTimestamp) có giá trị mới trước khi dựng response
        notificationRepository.saveAndFlush(notification);
        return toSent(List.of(notification)).get(0);
    }

    @Override
    @Transactional
    public void delete(String email, Long notificationId) {
        Poster poster = requirePoster(email);
        Notification notification = requireEditable(poster, notificationId);
        // Các dòng người nhận và dòng ban tự bị xóa theo (ON DELETE CASCADE ở V18)
        notificationRepository.delete(notification);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SentNotificationResponse> getSent(String email) {
        Poster poster = requirePoster(email);
        List<Notification> sent = poster.president()
                ? notificationRepository.findByCreatedByIsNotNullOrderByCreatedAtDescIdDesc()
                : notificationRepository.findByCreatedByIdOrderByCreatedAtDescIdDesc(poster.member().getId());
        return toSent(sent);
    }

    // ---------- Nội bộ ----------

    @Override
    @Transactional
    public void notifyMembers(Collection<Long> memberIds, NotificationCategory category, String title, String body,
                              String link, boolean important) {
        if (memberIds == null || memberIds.isEmpty()) {
            return;
        }
        // Bỏ id không tồn tại: nếu không còn ai thì không tạo thông báo mồ côi (không có người nhận)
        List<Long> existing = memberRepository.findExistingIds(memberIds.stream().distinct().toList());
        if (existing.isEmpty()) {
            return;
        }
        Notification notification = notificationRepository.save(Notification.builder()
                .scope(NotificationScope.PERSONAL)
                .category(Objects.requireNonNull(category))
                .title(title)
                .body(body)
                .link(link)
                .important(important)
                .build());   // createdBy = null: hệ thống gửi
        recipientRepository.insertForMembers(notification.getId(), existing);
        announceIfImportant(notification);
    }

    @Override
    @Transactional
    public void notifyClub(NotificationCategory category, String title, String body, String link, boolean important) {
        Notification notification = notificationRepository.save(Notification.builder()
                .scope(NotificationScope.CLUB)
                .category(Objects.requireNonNull(category))
                .title(title)
                .body(body)
                .link(link)
                .important(important)
                .build());   // createdBy = null: hệ thống gửi
        recipientRepository.insertForClub(notification.getId());
        announceIfImportant(notification);
    }

    // ---------- dùng chung ----------

    // Mọi đường tạo thông báo (BCN/Trưởng ban đăng, hệ thống gửi) đều đi qua đây → chỉ MỘT chỗ quyết định "có email".
    // Phát sau khi đã chốt người nhận; người nghe email chạy ở AFTER_COMMIT (NotificationEmailListener).
    // Sửa thông báo (update) không gửi lại email kể cả khi bật cờ quan trọng sau: tránh gửi trùng cho cả CLB
    private void announceIfImportant(Notification notification) {
        if (notification.isImportant()) {
            eventPublisher.publishEvent(new ImportantNotificationCreatedEvent(notification.getId()));
        }
    }

    private Member findMember(String email) {
        return memberRepository.findByAccountEmail(email)
                .orElseThrow(() -> new NotFoundException(MEMBER_NOT_FOUND));
    }

    // Không phải BCN cũng không phải Trưởng/Phó ban → 403. Thành viên thường, HR đều không đăng được (FR 3.2, 5.5)
    private Poster requirePoster(String email) {
        Member member = findMember(email);
        boolean president = member.getAccount().getRole() == AccountRole.PRESIDENT;
        Long managedDepartmentId = membershipRepository.findByMemberAccountEmailAndEndDateIsNull(email)
                .filter(m -> m.getPosition().isManager())
                .map(m -> m.getDepartment().getId())
                .orElse(null);
        if (!president && managedDepartmentId == null) {
            throw new ForbiddenException(NOT_ALLOWED_TO_POST);
        }
        return new Poster(member, president, managedDepartmentId);
    }

    // Sửa/xóa: 404 nếu không có; 409 nếu do hệ thống gửi (kể cả BCN); BCN sửa được mọi thông báo của người đăng,
    // Trưởng/Phó ban chỉ thông báo do chính mình tạo
    private Notification requireEditable(Poster poster, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new NotFoundException(NOTIFICATION_NOT_FOUND));
        if (notification.getCreatedBy() == null) {
            throw new ConflictException(SYSTEM_NOTIFICATION_READONLY);
        }
        if (!poster.president() && !notification.getCreatedBy().getId().equals(poster.member().getId())) {
            throw new ForbiddenException(NOT_YOUR_NOTIFICATION);
        }
        return notification;
    }

    // Dựng response phía người đăng cho nhiều thông báo: 1 câu lấy tên ban + 1 câu GROUP BY đếm người nhận
    private List<SentNotificationResponse> toSent(List<Notification> notifications) {
        if (notifications.isEmpty()) {
            return List.of();
        }
        List<Long> ids = notifications.stream().map(Notification::getId).toList();
        Map<Long, List<String>> departmentNames = departmentNamesOf(ids);
        Map<Long, CountRow> counts = recipientRepository.countByNotification(ids).stream()
                .collect(Collectors.toMap(CountRow::getNotificationId, Function.identity()));
        return notifications.stream()
                .map(n -> {
                    CountRow count = counts.get(n.getId());
                    return SentNotificationResponse.from(n,
                            departmentNames.getOrDefault(n.getId(), List.of()),
                            count == null ? 0 : count.getRecipientCount(),
                            count == null ? 0 : count.getReadCount());
                })
                .toList();
    }

    // notificationId → tên các ban (xếp theo tên). Danh sách rỗng thì khỏi hỏi DB (IN () là lỗi SQL)
    private Map<Long, List<String>> departmentNamesOf(List<Long> notificationIds) {
        if (notificationIds.isEmpty()) {
            return Map.of();
        }
        return notificationRepository.findDepartmentNames(notificationIds).stream()
                .collect(Collectors.groupingBy(DepartmentNameRow::getNotificationId,
                        Collectors.mapping(DepartmentNameRow::getDepartmentName, Collectors.toList())));
    }
}
