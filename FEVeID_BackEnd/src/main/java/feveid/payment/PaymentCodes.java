package feveid.payment;

import java.security.SecureRandom;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Mã thanh toán ghi trong nội dung chuyển khoản, vd "FEV7K2QXM9A".
// - Chỉ chữ in hoa + số: app ngân hàng hay bỏ dấu, bỏ ký tự đặc biệt, có app tự đổi sang chữ hoa
// - Bỏ 0/O, 1/I/L: người gõ tay nội dung khỏi nhầm
// - 8 ký tự ngẫu nhiên từ 31 ký tự ~ 8,5 * 10^11 khả năng: không đoán được mã của người khác
public final class PaymentCodes {
    public static final String PREFIX = "FEV";
    private static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final int RANDOM_LENGTH = 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    // Tìm mã trong cả câu nội dung (ngân hàng hay chèn thêm chữ trước/sau, vd "MBVCB.123.FEV7K2QXM9A.CT tu ...").
    // \b không dùng được vì ngân hàng có thể dính mã vào chữ khác -> chỉ cần đúng tiền tố + 8 ký tự hợp lệ
    private static final Pattern IN_CONTENT = Pattern.compile(PREFIX + "[" + ALPHABET + "]{" + RANDOM_LENGTH + "}");

    private PaymentCodes() {
    }

    public static String generate() {
        StringBuilder code = new StringBuilder(PREFIX);
        for (int i = 0; i < RANDOM_LENGTH; i++) {
            code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }

    // Dùng ở webhook (Bài 18.2). Đổi sang chữ hoa trước vì có app gửi nội dung chữ thường
    public static Optional<String> findIn(String content) {
        if (content == null) {
            return Optional.empty();
        }
        Matcher matcher = IN_CONTENT.matcher(content.toUpperCase());
        return matcher.find() ? Optional.of(matcher.group()) : Optional.empty();
    }
}
