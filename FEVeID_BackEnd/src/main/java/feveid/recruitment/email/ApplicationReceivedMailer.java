package feveid.recruitment.email;

import feveid.common.config.AsyncConfig;
import feveid.notification.email.EmailSender;
import feveid.recruitment.entity.RecruitmentApplication;
import feveid.recruitment.repository.RecruitmentApplicationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.Optional;

// Gửi email "đã nhận đơn" chạy NỀN trên luồng "mail-" (chung hàng đợi với email thông báo, Bài 17.4):
// khách bấm Nộp là có kết quả ngay, không đợi bưu điện
@Slf4j
@Component
@RequiredArgsConstructor
public class ApplicationReceivedMailer {
    private final RecruitmentApplicationRepository applicationRepository;
    private final EmailSender emailSender;

    @Async(AsyncConfig.MAIL_EXECUTOR)
    public void send(Long applicationId) {
        Optional<RecruitmentApplication> found = applicationRepository.findWithDetailsById(applicationId);
        if (found.isEmpty()) {
            log.warn("Đơn ứng tuyển {} không còn, không gửi email xác nhận", applicationId);
            return;
        }
        RecruitmentApplication application = found.get();
        ApplicationReceivedEmailContent content = ApplicationReceivedEmailContent.of(application.getFullName(),
                application.getRound().getName(), application.getDepartment().getName());
        try {
            emailSender.send(application.getEmail(), content.subject(), content.text());
            log.info("Đã gửi email xác nhận đơn ứng tuyển {} tới {}", applicationId, application.getEmail());
        } catch (Exception e) {
            // Đơn vẫn đã lưu, HR vẫn thấy; chỉ ghi log
            log.warn("Gửi email xác nhận đơn ứng tuyển {} thất bại: {}", applicationId, e.getMessage());
        }
    }
}
