package feveid.registration.service.impl;

import feveid.registration.repository.RegistrationRepository;
import feveid.registration.service.PaymentHoldExpiryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentHoldExpiryServiceImpl implements PaymentHoldExpiryService {
    private final RegistrationRepository registrationRepository;
    private final Clock clock;

    // TODO (chủ dự án viết, Bài 18.3):
    //  1. Lấy giờ hiện tại từ clock (KHÔNG dùng Instant.now(): test đặt giờ bằng đồng hồ giả)
    //  2. Gọi một hàm repository MỚI (tự viết, xem TODO trong RegistrationRepository) chuyển EXPIRED bằng
    //     MỘT câu UPDATE có điều kiện, nhận lại số dòng đã đổi
    //  3. Đổi được > 0 dòng thì log.info số lượng (0 dòng thì im lặng: job chạy mỗi phút, log 0 chỉ thêm rác)
    //  4. Trả về số dòng đã đổi
    // Hàm này cần transaction (câu UPDATE của @Modifying bắt buộc chạy trong transaction, thiếu thì lỗi
    // "No active transaction for update or delete query") -> gắn annotation gì?
    //
    // BẪY: đừng làm kiểu "đọc danh sách PENDING quá hạn rồi setStatus(EXPIRED) từng cái". Giữa lúc đọc và lúc
    // ghi, webhook có thể vừa xác nhận đăng ký đó (đã nhận tiền) -> mình ghi đè CONFIRMED thành EXPIRED:
    // lost update, đúng loại lỗi của race_cancelVsPayment ở 18.2. Test race_expireVsPayment bắt lỗi này
    @Override
    public int expireOverdue() {
        return 0;
    }
}
