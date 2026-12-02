import { ClockCircleOutlined } from "@ant-design/icons";
import { Alert, Descriptions, Flex, Typography } from "antd";
import type { PaymentInstructions } from "../api/types";
import { formatVnd } from "../lib/money";
import { formatMmSs, useCountdown } from "../lib/useCountdown";

// Màn hình chuyển khoản cho một đăng ký đang PENDING_PAYMENT (requirements 12.2, Bài 18.5), dùng chung cho member
// và khách. Chỉ hiển thị: việc hỏi "đã nhận tiền chưa" do component cha lo (mỗi bên hỏi một API khác nhau)
export function PaymentInstructionsCard({
  payment,
}: {
  payment: PaymentInstructions;
}) {
  const secondsLeft = useCountdown(payment.expiresAt);

  // Hết giờ mà backend chưa báo EXPIRED: job nhả chỗ chạy mỗi phút nên có thể trễ tới khoảng 1 phút.
  // Giấu QR để không ai chuyển tiền vào lúc này nữa; tiền đã chuyển trước đó vẫn được webhook nhận bình thường
  if (secondsLeft === 0) {
    return (
      <Alert
        type="warning"
        showIcon
        title="Đã hết thời gian giữ chỗ"
        description="Nếu bạn vừa chuyển khoản, hệ thống vẫn đang kiểm tra, vui lòng đợi trong giây lát. Đừng chuyển thêm lần nữa."
      />
    );
  }

  return (
    <Flex vertical gap={12}>
      <Alert
        type={secondsLeft <= 120 ? "warning" : "info"} // còn dưới 2 phút thì đổi màu cho gấp
        showIcon
        icon={<ClockCircleOutlined />}
        title={
          <>
            Giữ chỗ còn <strong>{formatMmSs(secondsLeft)}</strong>
          </>
        }
        description="Quét mã bằng app ngân hàng, giữ nguyên số tiền và nội dung chuyển khoản."
      />

      {/* Ảnh QR chuẩn VietQR do SePay vẽ từ số TK + số tiền + nội dung → app ngân hàng điền sẵn hết */}
      <img
        src={payment.qrImageUrl}
        alt={`Mã QR chuyển ${formatVnd(payment.amount)}`}
        style={{ width: "100%", maxWidth: 280, alignSelf: "center" }}
      />

      {/* Không quét được (vd đang xem trên chính điện thoại dùng để chuyển) → chép tay. copyable: nút sao chép */}
      <Descriptions
        column={1}
        size="small"
        bordered
        items={[
          {
            key: "amount",
            label: "Số tiền",
            children: (
              <Typography.Text strong copyable={{ text: String(payment.amount) }}>
                {formatVnd(payment.amount)}
              </Typography.Text>
            ),
          },
          {
            key: "code",
            label: "Nội dung",
            children: (
              <Typography.Text strong code copyable>
                {payment.paymentCode}
              </Typography.Text>
            ),
          },
          { key: "bank", label: "Ngân hàng", children: payment.bank },
          {
            key: "account",
            label: "Số tài khoản",
            children: (
              <Typography.Text copyable>{payment.accountNumber}</Typography.Text>
            ),
          },
          { key: "name", label: "Chủ tài khoản", children: payment.accountName },
        ]}
      />

      <Typography.Text type="secondary">
        Chuyển xong, trang này tự cập nhật sau vài giây. Nội dung thiếu mã{" "}
        <Typography.Text code>{payment.paymentCode}</Typography.Text> hoặc sai số
        tiền thì CLB phải đối soát tay, sẽ lâu hơn.
      </Typography.Text>
    </Flex>
  );
}
