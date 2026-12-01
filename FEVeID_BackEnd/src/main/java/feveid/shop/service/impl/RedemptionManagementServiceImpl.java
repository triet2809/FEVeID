package feveid.shop.service.impl;

import feveid.common.config.TimeConfig;
import feveid.common.exception.ConflictException;
import feveid.common.exception.NotFoundException;
import feveid.member.entity.Member;
import feveid.member.repository.MemberRepository;
import feveid.shop.dto.RedemptionResponse;
import feveid.shop.entity.Redemption;
import feveid.shop.enums.RedemptionStatus;
import feveid.shop.events.RedemptionDeliveredEvent;
import feveid.shop.repository.RedemptionRepository;
import feveid.shop.service.RedemptionManagementService;
import feveid.term.entity.Term;
import feveid.term.repository.TermRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RedemptionManagementServiceImpl implements RedemptionManagementService {

    // Thông báo lỗi dùng chung với test (RedemptionManagementTest)
    public static final String MEMBER_NOT_FOUND = "Không tìm thấy thành viên";
    public static final String TERM_NOT_FOUND = "Không tìm thấy kỳ";
    public static final String REDEMPTION_NOT_FOUND = "Không tìm thấy lượt đổi quà";
    public static final String DELIVER_NOT_RESERVED = "Chỉ trao được lượt đổi đang chờ nhận quà";

    public static final String CSV_HEADER = "Món quà,Họ tên,MSSV,Email,Điểm đã trừ,Trạng thái,Thời điểm đổi";
    private static final DateTimeFormatter CSV_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(TimeConfig.CLUB_ZONE);

    private final RedemptionRepository redemptionRepository;
    private final TermRepository termRepository;
    private final MemberRepository memberRepository;
    private final Clock clock;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(readOnly = true)
    public List<RedemptionResponse> getTermRedemptions(Long termId, RedemptionStatus status) {
        findTerm(termId);
        List<Redemption> redemptions = status == null
                ? redemptionRepository.findByRewardTermIdOrderByRewardIdAscMemberFullNameAscIdAsc(termId)
                : redemptionRepository.findByRewardTermIdAndStatusInOrderByRewardIdAscMemberFullNameAscIdAsc(
                termId, List.of(status));
        return redemptions.stream().map(RedemptionResponse::from).toList();
    }

    // Cùng ổ khóa với ShopServiceImpl.cancel: "trao" và "hủy" bấm cùng lúc thì một bên phải chờ,
    // rồi thấy trạng thái đã đổi -> 409. Không bao giờ có lượt vừa DELIVERED vừa được hoàn điểm
    @Override
    @Transactional
    public RedemptionResponse deliver(String staffEmail, Long redemptionId) {
        Member staff = memberRepository.findByAccountEmail(staffEmail)
                .orElseThrow(() -> new NotFoundException(MEMBER_NOT_FOUND));
        Redemption redemption = redemptionRepository.findByIdForUpdate(redemptionId)
                .orElseThrow(() -> new NotFoundException(REDEMPTION_NOT_FOUND));
        if (redemption.getStatus() != RedemptionStatus.RESERVED) {
            throw new ConflictException(DELIVER_NOT_RESERVED);
        }
        // Không cần gian hàng còn mở: trao quà ở buổi tổng kết, thường là sau khi đã đóng shop
        redemption.setStatus(RedemptionStatus.DELIVERED);
        redemption.setDeliveredAt(clock.instant());
        redemption.setDeliveredBy(staff);
        eventPublisher.publishEvent(new RedemptionDeliveredEvent(redemption.getId(), redemption.getMember().getId(),
                redemption.getReward().getName(), staff.getId()));
        return RedemptionResponse.from(redemption);
    }

    @Override
    @Transactional(readOnly = true)
    public CsvExport exportTermRedemptions(Long termId) {
        Term term = findTerm(termId);
        // Chỉ lượt đang chiếm món (cần chuẩn bị quà); lượt đã hủy không cần
        List<Redemption> redemptions = redemptionRepository
                .findByRewardTermIdAndStatusInOrderByRewardIdAscMemberFullNameAscIdAsc(termId, RedemptionStatus.ACTIVE);

        // ﻿ (BOM): không có thì Excel trên Windows đoán sai bảng mã, "Áo" thành "Ão"
        StringBuilder csv = new StringBuilder("﻿").append(CSV_HEADER).append("\r\n");
        for (Redemption r : redemptions) {
            Member member = r.getMember();
            csv.append(String.join(",",
                    cell(r.getReward().getName()),
                    cell(member.getFullName()),
                    cell(member.getStudentCode()),
                    cell(member.getAccount().getEmail()),
                    cell(String.valueOf(r.getPointsSpent())),
                    cell(statusLabel(r.getStatus())),
                    cell(CSV_TIME.format(r.getCreatedAt()))
            )).append("\r\n");  // CRLF: chuẩn CSV (RFC 4180), Excel đọc chắc chắn đúng
        }
        String fileName = "doi-qua-" + term.getName().toLowerCase().replaceAll("[^a-z0-9]+", "-") + ".csv";
        return new CsvExport(fileName, csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    // Một ô CSV. Luôn bọc trong "..." và nhân đôi dấu " bên trong (RFC 4180) để dấu phẩy/xuống dòng trong
    // tên không làm lệch cột. Ô bắt đầu bằng = + - @ (tab, CR) bị Excel hiểu là CÔNG THỨC: member đặt tên
    // "=HYPERLINK(...)" là chạy được khi HR mở file (CSV injection) -> thêm ' phía trước để Excel coi là chữ
    private static String cell(String value) {
        if (value == null) {
            return "\"\"";
        }
        String safe = !value.isEmpty() && "=+-@\t\r".indexOf(value.charAt(0)) >= 0 ? "'" + value : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private static String statusLabel(RedemptionStatus status) {
        return switch (status) {
            case RESERVED -> "Chờ nhận";
            case DELIVERED -> "Đã trao";
            case CANCELLED -> "Đã hủy";
        };
    }

    private Term findTerm(Long termId) {
        return termRepository.findById(termId).orElseThrow(() -> new NotFoundException(TERM_NOT_FOUND));
    }
}
