package feveid.recruitment.events;

// Phát khi khách nộp đơn thành công. ApplicationReceivedEmailListener nghe để gửi email "đã nhận đơn"
public record ApplicationSubmittedEvent(Long applicationId) {
}
