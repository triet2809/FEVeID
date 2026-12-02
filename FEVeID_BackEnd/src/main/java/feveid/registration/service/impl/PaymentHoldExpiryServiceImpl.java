package feveid.registration.service.impl;

import feveid.registration.repository.RegistrationRepository;
import feveid.registration.service.PaymentHoldExpiryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentHoldExpiryServiceImpl implements PaymentHoldExpiryService {
    private final RegistrationRepository registrationRepository;
    private final Clock clock;
    // lost update, đúng loại lỗi của race_cancelVsPayment ở 18.2. Test race_expireVsPayment bắt lỗi này

    @Override
    @Transactional
    public int expireOverdue() {
        int expired = registrationRepository.expireOverdue(clock.instant());
        if(expired > 0){
            log.info("Hết hạn giữ chỗ: {} đăng ký -> EXPIRED", expired);
        }
        return expired;
    }
}
