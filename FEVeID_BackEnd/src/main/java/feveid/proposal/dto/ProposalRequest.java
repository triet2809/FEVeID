package feveid.proposal.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.Instant;

// Nội dung đề xuất, dùng cho cả tạo và sửa. Lưu nháp chỉ cần tên; các mục bắt buộc khi GỬI được kiểm tra ở service
// (ProposalServiceImpl.ensureReadyToSubmit), vì bản nháp được phép dở dang
public record ProposalRequest(
        @NotBlank(message = "Nhập tên sự kiện đề xuất")
        @Size(max = 200, message = "Tên tối đa 200 ký tự")
        String title,

        @Size(max = 2000, message = "Mục tiêu tối đa 2000 ký tự")
        String objective,

        @Size(max = 10000, message = "Kế hoạch tối đa 10000 ký tự")
        String planDescription,

        // ISO có múi giờ, vd "2027-01-10T08:00:00+07:00"
        Instant expectedStartAt,
        Instant expectedEndAt,

        @Size(max = 300, message = "Địa điểm tối đa 300 ký tự")
        String expectedLocation,

        @Positive(message = "Quy mô phải lớn hơn 0")
        Integer expectedParticipants,

        // Theo đồng. Trần 1 tỷ chặn gõ thừa số 0
        @PositiveOrZero(message = "Ngân sách không được âm")
        @Max(value = 1_000_000_000, message = "Ngân sách tối đa 1 tỷ đồng")
        Long estimatedBudget,

        Long departmentId,

        // Link Google Drive/Docs của file kế hoạch (chốt 03/12)
        @Size(max = 500, message = "Link tối đa 500 ký tự")
        @Pattern(regexp = "^https?://\\S+$", message = "Link tài liệu phải bắt đầu bằng http:// hoặc https://")
        String planDocumentUrl
) {
    public ProposalRequest {
        title = trimToNull(title);
        objective = trimToNull(objective);
        planDescription = trimToNull(planDescription);
        expectedLocation = trimToNull(expectedLocation);
        planDocumentUrl = trimToNull(planDocumentUrl);
    }

    // Ô để trống ở form gửi lên "" -> lưu null, để "chưa điền" chỉ có một cách biểu diễn
    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @JsonIgnore
    @AssertTrue(message = "Thời gian kết thúc phải sau thời gian bắt đầu")
    public boolean isTimeOrdered() {
        return expectedStartAt == null || expectedEndAt == null || expectedEndAt.isAfter(expectedStartAt);
    }
}
