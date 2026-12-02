import { Alert, Descriptions, Form, Input, Modal, Radio, Tag } from "antd";
import type { PaymentResolution, PaymentTransactionResponse } from "../api/types";
import { formatVnd } from "../lib/money";
import { formatDateTime } from "../lib/time";
import { REGISTRATION_STATUS_TAGS } from "../registrations/registrationLabels";
import { PAYMENT_OUTCOME_TAGS, PAYMENT_RESOLUTION_LABELS } from "./paymentLabels";
import { useResolvePayment } from "./paymentQueries";

type FormValues = { resolution: PaymentResolution; paymentCode?: string; note: string };

type Props = {
  transaction: PaymentTransactionResponse;
  onClose: () => void;
};

// HR ghi lại cách xử lý một giao dịch cần đối soát (Bài 18.4). Backend kiểm tra lại mọi thứ (mã, trạng thái đăng ký,
// đã có người xử lý chưa); ở đây chỉ gợi ý và cảnh báo. Trang cha chỉ vẽ modal khi đã chọn giao dịch → mỗi lần mở là
// một form mới (không còn giá trị của giao dịch trước)
export function ResolvePaymentModal({ transaction: tx, onClose }: Props) {
  const [form] = Form.useForm<FormValues>();
  const resolution = Form.useWatch("resolution", form);
  const typedCode = Form.useWatch("paymentCode", form);
  const resolve = useResolvePayment(onClose);

  const outcome = PAYMENT_OUTCOME_TAGS[tx.outcome];
  const registration = tx.registration;
  // Chỉ biết giá vé của đăng ký mà mã trong nội dung trỏ tới; HR gõ mã khác thì backend không so tiền (xem service)
  const sameRegistration =
    registration != null && typedCode?.trim().toUpperCase() === registration.paymentCode;
  const short = sameRegistration && tx.amount < registration.amount;

  const submit = (values: FormValues) =>
    resolve.mutate({
      id: tx.id,
      request: {
        resolution: values.resolution,
        paymentCode: values.resolution === "CONFIRMED_REGISTRATION" ? values.paymentCode?.trim() : undefined,
        note: values.note,
      },
    });

  return (
    <Modal
      title="Xử lý giao dịch"
      open
      okText="Lưu"
      cancelText="Đóng"
      confirmLoading={resolve.isPending}
      onOk={() => form.submit()}
      onCancel={onClose}
      width={640}
    >
      <Descriptions size="small" column={1} bordered style={{ marginBottom: 16 }}>
        <Descriptions.Item label="Số tiền">{formatVnd(tx.amount)}</Descriptions.Item>
        <Descriptions.Item label="Nội dung">{tx.content || "—"}</Descriptions.Item>
        <Descriptions.Item label="Nhận lúc">{formatDateTime(tx.receivedAt)}</Descriptions.Item>
        <Descriptions.Item label="Kết quả">
          <Tag color={outcome.color}>{outcome.label}</Tag>
        </Descriptions.Item>
        {registration && (
          <Descriptions.Item label="Đăng ký theo mã">
            {registration.fullName} · {registration.eventName} · vé {formatVnd(registration.amount)}{" "}
            <Tag color={REGISTRATION_STATUS_TAGS[registration.status].color}>
              {REGISTRATION_STATUS_TAGS[registration.status].label}
            </Tag>
          </Descriptions.Item>
        )}
      </Descriptions>
      <Alert type="info" showIcon title={outcome.hint} style={{ marginBottom: 16 }} />

      <Form
        form={form}
        layout="vertical"
        initialValues={{ paymentCode: tx.paymentCode }}
        onFinish={submit}
      >
        <Form.Item name="resolution" label="Cách xử lý" rules={[{ required: true, message: "Chọn cách xử lý" }]}>
          <Radio.Group
            options={(Object.keys(PAYMENT_RESOLUTION_LABELS) as PaymentResolution[]).map((value) => ({
              value,
              label: PAYMENT_RESOLUTION_LABELS[value],
            }))}
          />
        </Form.Item>
        {resolution === "CONFIRMED_REGISTRATION" && (
          <>
            <Form.Item
              name="paymentCode"
              label="Mã thanh toán của đăng ký cần xác nhận"
              extra="Đăng ký phải đang chờ thanh toán. Xem mã ở danh sách đăng ký của sự kiện, hoặc hỏi người chuyển."
              rules={[
                { required: true, message: "Nhập mã thanh toán" },
                { pattern: /^\s*fev[a-z0-9]{8}\s*$/i, message: "Mã gồm FEV + 8 ký tự" },
              ]}
            >
              <Input placeholder="FEV..." style={{ textTransform: "uppercase" }} />
            </Form.Item>
            {short && (
              <Alert
                type="warning"
                showIcon
                style={{ marginBottom: 16 }}
                title={`Giao dịch này (${formatVnd(tx.amount)}) ít hơn giá vé (${formatVnd(registration.amount)}).`}
                description="Chỉ xác nhận khi người đó đã chuyển đủ qua nhiều lần, hoặc CLB đồng ý nhận thiếu. Ghi rõ lý do bên dưới."
              />
            )}
          </>
        )}
        <Form.Item
          name="note"
          label="Ghi chú"
          rules={[
            { required: true, whitespace: true, message: "Nhập ghi chú (ai chuyển, đã hoàn qua đâu...)" },
            { max: 500, message: "Tối đa 500 ký tự" },
          ]}
        >
          <Input.TextArea rows={3} placeholder="vd: Đã hoàn 10.000 đ qua MB lúc 15:00" />
        </Form.Item>
      </Form>
    </Modal>
  );
}
