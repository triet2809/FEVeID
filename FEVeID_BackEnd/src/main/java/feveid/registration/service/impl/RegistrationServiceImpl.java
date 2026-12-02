package feveid.registration.service.impl;

import feveid.common.exception.BadRequestException;
import feveid.common.exception.ConflictException;
import feveid.common.exception.ForbiddenException;
import feveid.common.exception.NotFoundException;
import feveid.event.entity.Event;
import feveid.event.enums.EventStatus;
import feveid.event.enums.EventVisibility;
import feveid.event.repository.EventRepository;
import feveid.event.schedule.EventStatusCalculator;
import feveid.event.schedule.RegistrationWindow;
import feveid.member.entity.Member;
import feveid.member.repository.MemberRepository;
import feveid.payment.PaymentCodes;
import feveid.payment.config.PaymentSettings;
import feveid.registration.checkin.CheckInCodes;
import feveid.registration.dto.*;
import feveid.registration.entity.Registration;
import feveid.registration.enums.RegistrationStatus;
import feveid.registration.repository.RegistrationRepository;
import feveid.registration.service.RegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RegistrationServiceImpl implements RegistrationService {

    // Thông báo lỗi dùng chung với test (RegistrationTest kiểm tra đúng lý do bị từ chối)
    public static final String EVENT_NOT_FOUND = "Không tìm thấy sự kiện";
    public static final String NOT_OPEN = "Sự kiện chưa mở hoặc đã đóng đăng ký";
    public static final String ALREADY_REGISTERED = "Bạn đã đăng ký sự kiện này rồi";
    public static final String FULL = "Sự kiện đã hết chỗ";
    public static final String MEMBERS_ONLY = "Sự kiện chỉ dành cho thành viên CLB";
    public static final String EMAIL_ALREADY_REGISTERED = "Email này đã đăng ký sự kiện";
    public static final String NOT_ONGOING = "Chỉ check-in được khi sự kiện đang diễn ra";
    public static final String INVALID_CODE = "Mã check-in không đúng hoặc đã hết hạn, hãy quét lại mã trên màn hình";
    public static final String REGISTRATION_NOT_FOUND = "Không tìm thấy đăng ký";
    public static final String NOT_CHECKABLE = "Đăng ký này không còn hiệu lực để check-in";
    public static final String FINALIZED = "Sự kiện đã chốt, không thể check-in thêm";
    public static final String PAYMENT_NOT_CONFIGURED = "CLB chưa cấu hình tài khoản nhận tiền, chưa thể đăng ký sự kiện có phí";
    public static final String PAID_CANNOT_CANCEL = "Vé đã thanh toán, liên hệ BCN để hủy và hoàn tiền";
    public static final String PAID_WALK_IN = "Sự kiện có phí: cần đăng ký và thanh toán trước khi check-in";

    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final MemberRepository memberRepository;
    private final PaymentSettings paymentSettings;
    private final Clock clock;

    @Override
    @Transactional
    public RegistrationResponse register(String email, Long eventId) {
        Instant now = clock.instant();
        Member member = findMember(email);
        Event event = lockPublishedEvent(eventId, now);   // bước 1, 2
        ensureRegistrationOpen(event, now);               // bước 3
        // 4. Đã có đăng ký còn hiệu lực (CONFIRMED...). Đăng ký đã hủy thì không tính
        if (registrationRepository.existsByEventIdAndMemberIdAndStatusIn(eventId, member.getId(), RegistrationStatus.ACTIVE)) {
            throw new ConflictException(ALREADY_REGISTERED);
        }
        ensureSeatAvailable(event);                       // bước 5
        Registration registration = newRegistration(event, now)   // bước 6
                .member(member)
                .build();
        return RegistrationResponse.from(registrationRepository.save(registration), paymentSettings);
    }

    // Khách (requirements 12.1, 12.2): cùng thứ tự khóa -> kiểm tra -> ghi như member. Member và khách cùng khóa
    // một dòng sự kiện nên dùng chung số chỗ mà không chen nhau
    @Override
    @Transactional
    public RegistrationResponse registerGuest(Long eventId, GuestRegistrationRequest request) {
        Instant now = clock.instant();
        Event event = lockPublishedEvent(eventId, now);
        // Khách không được thấy sự kiện này -> 404 giống trang công khai (PublicEventServiceImpl.getEvent)
        if (!event.isVisibleToGuests()) {
            throw new NotFoundException(EVENT_NOT_FOUND);
        }
        // Khách thấy được (INTERNAL được chọn hiện công khai) nhưng không đăng ký được
        if (event.getVisibility() != EventVisibility.PUBLIC) {
            throw new ForbiddenException(MEMBERS_ONLY);
        }
        ensureRegistrationOpen(event, now);
        if (registrationRepository.existsByEventIdAndGuestEmailIgnoreCaseAndStatusIn(
                eventId, request.email(), RegistrationStatus.ACTIVE)) {
            throw new ConflictException(EMAIL_ALREADY_REGISTERED);
        }
        ensureSeatAvailable(event);
        Registration registration = newRegistration(event, now)
                .guestName(request.fullName())
                .guestEmail(request.email())
                .guestPhone(request.phone())
                .guestSchool(request.school())
                .build();
        return RegistrationResponse.from(registrationRepository.save(registration), paymentSettings);
    }

    // 6. Miễn phí: đăng ký xong là CONFIRMED luôn. Có phí (Bài 18.1): PENDING_PAYMENT, chiếm một chỗ (ACTIVE)
    //    tới hạn thanh toán; số tiền chụp lại từ giá vé lúc này
    private Registration.RegistrationBuilder newRegistration(Event event, Instant now) {
        Registration.RegistrationBuilder builder = Registration.builder().event(event);
        if (!event.isPaid()) {
            return builder.status(RegistrationStatus.CONFIRMED);
        }
        if (!paymentSettings.isConfigured()) {
            throw new ConflictException(PAYMENT_NOT_CONFIGURED);
        }
        return builder
                .status(RegistrationStatus.PENDING_PAYMENT)
                .amount(event.getPrice())
                .paymentCode(newPaymentCode())
                .paymentExpiresAt(now.plus(paymentSettings.getHold()));
    }

    // Trùng mã đã có là cực hiếm (8 ký tự ngẫu nhiên) nhưng unique index V19 sẽ làm request lỗi 500 -> kiểm tra trước
    private String newPaymentCode() {
        String code;
        do {
            code = PaymentCodes.generate();
        } while (registrationRepository.existsByPaymentCode(code));
        return code;
    }

    // 1. Lấy sự kiện và KHÓA dòng của nó (SELECT ... FOR UPDATE).
    //    Transaction khác gọi cùng eventId sẽ đứng đợi ở đây cho tới khi transaction của mình commit.
    // 2. Bản nháp: không được biết là có -> 404 như không tồn tại
    private Event lockPublishedEvent(Long eventId, Instant now) {
        Event event = eventRepository.findByIdForUpdate(eventId)
                .orElseThrow(() -> new NotFoundException(EVENT_NOT_FOUND));
        if (statusOf(event, now) == EventStatus.DRAFT) {
            throw new NotFoundException(EVENT_NOT_FOUND);
        }
        return event;
    }

    // 3. Ngoài giờ mở đăng ký. isOpen đã tự từ chối CANCELLED và COMPLETED
    private static void ensureRegistrationOpen(Event event, Instant now) {
        if (!RegistrationWindow.isOpen(statusOf(event, now), event.getRegistrationOpensAt(),
                event.getRegistrationClosesAt(), now)) {
            throw new ConflictException(NOT_OPEN);
        }
    }

    // 5. Hết chỗ. capacity null = không giới hạn nên bỏ qua bước đếm.
    //    Chỉ đúng khi đã khóa dòng sự kiện trước (lockPublishedEvent)
    private void ensureSeatAvailable(Event event) {
        if (event.getCapacity() != null) {
            long used = registrationRepository.countByEventIdAndStatusIn(event.getId(), RegistrationStatus.ACTIVE);
            if (used >= event.getCapacity()) {
                throw new ConflictException(FULL);
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentStatusResponse getPaymentStatus(Long eventId, String paymentCode) {
        // Mã luôn lưu chữ hoa; người dùng/trình duyệt gửi chữ thường vẫn tìm được
        return registrationRepository.findByPaymentCodeAndEventId(paymentCode.trim().toUpperCase(Locale.ROOT), eventId)
                .map(PaymentStatusResponse::from)
                .orElseThrow(() -> new NotFoundException(REGISTRATION_NOT_FOUND));
    }

    // Hủy được khi đăng ký còn hiệu lực và sự kiện còn đang mở đăng ký (requirements 12.2: "hủy trước hạn")
    @Override
    @Transactional
    public RegistrationResponse cancel(String email, Long registrationId) {
        Instant now = clock.instant();
        Member member = findMember(email);
        // Đăng ký của người khác -> 404 như không tồn tại (không để lộ id nào là của ai)
        Registration registration = registrationRepository.findByIdAndMemberIdForUpdate(registrationId, member.getId())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đăng ký"));
        if (!RegistrationStatus.ACTIVE.contains(registration.getStatus())) {
            throw new ConflictException("Đăng ký này đã hủy hoặc không còn hiệu lực");
        }
        // Đã trả tiền thì hủy là phải hoàn tiền: hệ thống không tự chuyển tiền đi được -> để BCN/HR xử lý
        if (isPaidUp(registration)) {
            throw new ConflictException(PAID_CANNOT_CANCEL);
        }
        if (!canCancel(registration, now)) {
            throw new ConflictException("Đã hết hạn hủy đăng ký");
        }
        registration.setStatus(RegistrationStatus.CANCELLED);
        registration.setCancelledAt(now);
        return RegistrationResponse.from(registration, paymentSettings);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MyRegistrationResponse> getMyRegistrations(String email) {
        Instant now = clock.instant();
        Member member = findMember(email);
        return registrationRepository.findByMemberIdOrderByCreatedAtDescIdDesc(member.getId()).stream()
                .map(registration -> MyRegistrationResponse.from(registration,
                        statusOf(registration.getEvent(), now), canCancel(registration, now), paymentSettings))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventRegistrationResponse> getEventRegistrations(Long eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new NotFoundException(EVENT_NOT_FOUND);
        }
        return registrationRepository.findByEventIdOrderByCreatedAtAscIdAsc(eventId).stream()
                .map(EventRegistrationResponse::from)
                .toList();
    }

    // ---------- Check-in (Bài 12) ----------

    // Chỉ đọc nên không cần khóa. Mã tính lại mỗi lần gọi (CheckInCodes), không ghi gì vào DB
    @Override
    @Transactional(readOnly = true)
    public CheckInCodeResponse getCheckInCode(Long eventId) {
        Instant now = clock.instant();
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException(EVENT_NOT_FOUND));
        if (statusOf(event, now) != EventStatus.ONGOING) {
            throw new ConflictException(NOT_ONGOING);
        }
        return new CheckInCodeResponse(
                CheckInCodes.codeAt(event.getCheckInSecret(), now),
                CheckInCodes.expiresAt(now),
                registrationRepository.countByEventIdAndStatus(eventId, RegistrationStatus.CHECKED_IN),
                registrationRepository.countByEventIdAndStatusIn(eventId, RegistrationStatus.ACTIVE));
    }

    // Member tự quét QR. Thứ tự giống register(): khóa -> kiểm tra -> ghi
    @Override
    @Transactional
    public CheckInResponse checkIn(String email, Long eventId, String code) {
        Instant now = clock.instant();
        Member member = findMember(email);
        // 1. Khóa dòng sự kiện trước: member bấm 5 lần hoặc 8 người giành chỗ cuối sẽ phải xếp hàng ở đây
        // không có / không thấy bản nháp -> 404
        Event event = lockPublishedEvent(eventId, now);
        // 2. chỉ check in trong giai đoạn ONGOING
        if (statusOf(event, now) != EventStatus.ONGOING) {
            throw new ConflictException(NOT_ONGOING);
        }
        // 3. Mã sai, của sự kiện khác, hoặc quá 60 giây
        if (!CheckInCodes.verify(event.getCheckInSecret(), code, now)) {
            throw new BadRequestException(INVALID_CODE);
        }
        // 4. đã có đăng kí còn hiệu lực --> xử lý theo trạng thái
        Optional<Registration> found = registrationRepository.findByEventIdAndMemberIdAndStatusIn(eventId, member.getId(), RegistrationStatus.ACTIVE);
        if (found.isPresent()) {
            Registration registration = found.get();
            if (registration.getStatus() == RegistrationStatus.CONFIRMED) {
                // Entity đang được Hibernate theo dõi -> tự UPDATE khi commit, không cần save()
                registration.setStatus(RegistrationStatus.CHECKED_IN);
                registration.setCheckedInAt(now);
            } else if (registration.getStatus() != RegistrationStatus.CHECKED_IN) {
                // PENDING_PAYMENT: Chưa thanh toán
                throw new ConflictException(NOT_CHECKABLE);
            }
            // CHECKED_IN rồi: không ghi gì, trả về giờ checkin lần đầu
            return CheckInResponse.from(registration);
        }
        // 5. Chưa đăng kí mà có mặt: Còn chỗ thì tạo đăng kí check in luôn
        // Bỏ qua giờ mở đăng kí, nhưng vẫn tính số chỗ -> chỉ đúng vì đã khóa ở bước 1.
        // Sự kiện có phí thì không: quét QR không thể thay cho việc trả tiền
        if (event.isPaid()) {
            throw new ConflictException(PAID_WALK_IN);
        }
        ensureSeatAvailable(event);
        Registration walkIn = Registration.builder()
                .event(event)
                .member(member)
                .status(RegistrationStatus.CHECKED_IN)
                .checkedInAt(now)
                .build();
        return CheckInResponse.from(registrationRepository.save(walkIn));

    }

    // HR/BCN checkin tay: dự phòng khi không quét được
    @Override
    @Transactional
    public EventRegistrationResponse checkInManually(String staffEmail, Long eventId, Long registrationId) {
        Instant now = clock.instant();
        Member staff = findMember(staffEmail);
        // Cùng khóa với checkIn(): member tự quét với HR bấm tay cùng lúc thì lần lượt từng người
        Event event = lockPublishedEvent(eventId, now);
        // Check-in bù (chốt 27/11): HR check-in tay được cả sau khi kết thúc, cho tới lúc chốt sự kiện.
        // Member tự quét QR thì vẫn chỉ trong ONGOING (checkIn ở trên)
        if (event.isFinalized()) {
            throw new ConflictException(FINALIZED);
        }
        EventStatus status = statusOf(event, now);
        if (status != EventStatus.ONGOING && status != EventStatus.COMPLETED) {
            throw new ConflictException(NOT_ONGOING);
        }
        // Đăng kí phải thuộc đúng sự kiện trên URL
        Registration registration = registrationRepository.findByIdAndEventId(registrationId, eventId)
                .orElseThrow(() -> new NotFoundException(REGISTRATION_NOT_FOUND));
        if (registration.getStatus() == RegistrationStatus.CONFIRMED) {
            registration.setStatus(RegistrationStatus.CHECKED_IN);
            registration.setCheckedInAt(now);
            registration.setCheckedInBy(staff);
        } else if (registration.getStatus() != RegistrationStatus.CHECKED_IN) {
            // CANCELLED / EXPIRED / NO_SHOW / PENDING_PAYMENT
            throw new ConflictException(NOT_CHECKABLE);
        }
        return EventRegistrationResponse.from(registration);
    }

    // Dùng chung cho cancel() và cờ cancellable ở "Sự kiện của tôi": nút Hủy hiện ra thì bấm phải được
    private static boolean canCancel(Registration registration, Instant now) {
        Event event = registration.getEvent();
        return RegistrationStatus.ACTIVE.contains(registration.getStatus())
                && !isPaidUp(registration)
                && RegistrationWindow.isOpen(statusOf(event, now),
                event.getRegistrationOpensAt(), event.getRegistrationClosesAt(), now);
    }

    // Vé có phí đã nhận tiền (CONFIRMED / CHECKED_IN). PENDING_PAYMENT thì chưa trả nên vẫn tự hủy được
    private static boolean isPaidUp(Registration registration) {
        return registration.isPaid() && registration.getStatus() != RegistrationStatus.PENDING_PAYMENT;
    }

    private Member findMember(String email) {
        // Đã qua bộ lọc JWT nên tài khoản chắc chắn tồn tại; không có hồ sơ member là lỗi dữ liệu
        return memberRepository.findByAccountEmail(email)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hồ sơ thành viên"));
    }

    private static EventStatus statusOf(Event event, Instant now) {
        return EventStatusCalculator.compute(event.getPublication(), event.phaseSlots(), now).status();
    }
}
