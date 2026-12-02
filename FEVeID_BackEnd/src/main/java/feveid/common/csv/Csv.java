package feveid.common.csv;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.stream.Collectors;

// Ghép file CSV mở được bằng Excel. Dùng chung cho mọi nút "Xuất CSV" (đổi quà Bài 15.4, ứng viên CTV Bài 20)
public final class Csv {

    private Csv() {
    }

    // BOM đứng đầu file: không có thì Excel trên Windows đoán sai bảng mã, "Áo" thành "Ão"
    public static StringBuilder start(String header) {
        return new StringBuilder("\uFEFF").append(header).append("\r\n");
    }

    // CRLF: chuẩn CSV (RFC 4180), Excel đọc chắc chắn đúng
    public static void appendRow(StringBuilder csv, String... values) {
        csv.append(Arrays.stream(values).map(Csv::cell).collect(Collectors.joining(","))).append("\r\n");
    }

    public static byte[] toBytes(StringBuilder csv) {
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    // Một ô CSV. Luôn bọc trong "..." và nhân đôi dấu " bên trong (RFC 4180) để dấu phẩy/xuống dòng trong
    // nội dung không làm lệch cột. Ô bắt đầu bằng = + - @ (tab, CR) bị Excel hiểu là CÔNG THỨC: người dùng nhập
    // "=HYPERLINK(...)" là chạy được khi HR mở file (CSV injection) -> thêm ' phía trước để Excel coi là chữ
    static String cell(String value) {
        if (value == null) {
            return "\"\"";
        }
        String safe = !value.isEmpty() && "=+-@\t\r".indexOf(value.charAt(0)) >= 0 ? "'" + value : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
