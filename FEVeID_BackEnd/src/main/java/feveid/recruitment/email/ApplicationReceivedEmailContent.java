package feveid.recruitment.email;

// Email "CLB đã nhận đơn ứng tuyển" (Bài 20). Hàm thuần (không Spring, không DB) -> test bằng JUnit thường
public record ApplicationReceivedEmailContent(String subject, String text) {

    static final String SUBJECT = "[FEVeID] Đã nhận đơn ứng tuyển CTV";

    public static ApplicationReceivedEmailContent of(String applicantName, String roundName, String departmentName) {
        String text = "Chào " + applicantName + ",\n\n"
                + "CLB đã nhận được đơn ứng tuyển cộng tác viên của bạn.\n\n"
                + "- Đợt tuyển: " + roundName + '\n'
                + "- Ban mong muốn: " + departmentName + '\n'
                + "\nBan Nhân sự sẽ xem hồ sơ và liên hệ với bạn qua email hoặc số điện thoại đã đăng ký "
                + "về các vòng tiếp theo. Cảm ơn bạn đã quan tâm tới CLB!"
                + "\n\n—\nEmail tự động từ hệ thống FEVeID, vui lòng không trả lời email này.";
        return new ApplicationReceivedEmailContent(SUBJECT, text);
    }
}
