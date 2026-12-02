import { Button, DatePicker, Form, Input, InputNumber, Select, Space } from "antd";
import type { Dayjs } from "dayjs";
import type { ProposalRequest, ProposalResponse } from "../api/types";
import { toIso, toPickerValue } from "../lib/time";
import { useDepartments } from "../notifications/notificationQueries";

// Giá trị bên trong form: 2 mốc thời gian gộp thành 1 ô chọn khoảng (giống ô đăng ký ở EventInfoForm)
type FormValues = {
  title: string;
  objective?: string;
  planDescription?: string;
  expectedTime?: [Dayjs, Dayjs] | null;
  expectedLocation?: string;
  expectedParticipants?: number | null;
  estimatedBudget?: number | null;
  departmentId?: number | null;
  planDocumentUrl?: string;
};

function toFormValues(proposal: ProposalResponse | undefined): FormValues {
  if (!proposal) {
    return { title: "" };
  }
  const start = toPickerValue(proposal.expectedStartAt);
  const end = toPickerValue(proposal.expectedEndAt);
  return {
    title: proposal.title,
    objective: proposal.objective,
    planDescription: proposal.planDescription,
    expectedTime: start && end ? [start, end] : null,
    expectedLocation: proposal.expectedLocation,
    expectedParticipants: proposal.expectedParticipants,
    estimatedBudget: proposal.estimatedBudget,
    departmentId: proposal.departmentId,
    planDocumentUrl: proposal.planDocumentUrl,
  };
}

// Ô trống "" vẫn gửi lên: backend tự đổi "" thành null (ProposalRequest), nên xóa trắng một ô là xóa được thật
function toRequest(values: FormValues): ProposalRequest {
  return {
    title: values.title,
    objective: values.objective ?? "",
    planDescription: values.planDescription ?? "",
    expectedStartAt: toIso(values.expectedTime?.[0]),
    expectedEndAt: toIso(values.expectedTime?.[1]),
    expectedLocation: values.expectedLocation ?? "",
    expectedParticipants: values.expectedParticipants ?? undefined,
    estimatedBudget: values.estimatedBudget ?? undefined,
    departmentId: values.departmentId ?? undefined,
    planDocumentUrl: values.planDocumentUrl ?? "",
  };
}

type ProposalFormProps = {
  proposal?: ProposalResponse; // không truyền = tạo mới
  saving: boolean;
  // andSubmit = true: bấm "Lưu và gửi" → trang lưu xong rồi gọi tiếp API gửi
  onSave: (request: ProposalRequest, andSubmit: boolean) => void;
};

// Lưu nháp chỉ cần tên. Các mục đánh dấu * chỉ bắt buộc khi gửi: backend kiểm tra và báo một lần các mục còn thiếu
export function ProposalForm({ proposal, saving, onSave }: ProposalFormProps) {
  const [form] = Form.useForm<FormValues>();
  const departments = useDepartments(true);

  return (
    <Form<FormValues>
      form={form}
      key={proposal?.id ?? "new"}
      layout="vertical"
      initialValues={toFormValues(proposal)}
      style={{ maxWidth: 720 }}
      // Enter trong ô nhập = lưu nháp (an toàn hơn gửi luôn)
      onFinish={(values) => onSave(toRequest(values), false)}
    >
      <Form.Item
        label="Tên sự kiện"
        name="title"
        rules={[
          { required: true, whitespace: true, message: "Nhập tên sự kiện đề xuất" },
          { max: 200, message: "Tối đa 200 ký tự" },
        ]}
      >
        <Input />
      </Form.Item>

      <Form.Item label="Mục tiêu *" name="objective" rules={[{ max: 2000, message: "Tối đa 2000 ký tự" }]}>
        <Input.TextArea autoSize={{ minRows: 2, maxRows: 6 }} showCount maxLength={2000} />
      </Form.Item>

      <Form.Item
        label="Kế hoạch *"
        name="planDescription"
        extra="Nội dung chương trình, phân công, timeline chuẩn bị..."
        rules={[{ max: 10000, message: "Tối đa 10000 ký tự" }]}
      >
        <Input.TextArea autoSize={{ minRows: 4, maxRows: 14 }} showCount maxLength={10000} />
      </Form.Item>

      <Form.Item label="Thời gian dự kiến *" name="expectedTime">
        <DatePicker.RangePicker showTime={{ format: "HH:mm" }} format="DD/MM/YYYY HH:mm" />
      </Form.Item>

      <Form.Item label="Địa điểm *" name="expectedLocation" rules={[{ max: 300, message: "Tối đa 300 ký tự" }]}>
        <Input />
      </Form.Item>

      <Space size="large" wrap>
        <Form.Item label="Quy mô (người)" name="expectedParticipants">
          <InputNumber min={1} precision={0} style={{ width: 160 }} />
        </Form.Item>

        <Form.Item
          label="Ngân sách dự kiến"
          name="estimatedBudget"
          rules={[{ type: "number", min: 0, max: 1_000_000_000, message: "Từ 0 đến 1 tỷ đồng" }]}
        >
          <InputNumber<number>
            min={0}
            max={1_000_000_000}
            step={100_000}
            precision={0}
            // Khác ô giá vé (luôn có số): ô này được để trống. antd đưa "" cho ô trống → phải hiện "" chứ không "0".
            // parser chỉ bỏ dấu chấm và trả CHUỖI chữ số (parser mặc định của antd cũng trả chuỗi): "" = trống → null.
            // Trả số 0 thì xóa trắng thành "ngân sách 0 đ"; trả NaN thì antd bỏ qua và giữ số cũ.
            // Kiểu TS của prop ghi là number nên phải ép kiểu
            formatter={(value) => {
              const raw = String(value ?? ""); // kiểu TS ghi number, nhưng lúc chạy có thể là ""
              return raw === "" ? "" : Number(raw).toLocaleString("vi-VN");
            }}
            parser={(text) => (text ?? "").replace(/\D/g, "") as unknown as number}
            suffix="đ"
            style={{ width: 200 }}
          />
        </Form.Item>

        <Form.Item label="Ban phụ trách" name="departmentId">
          <Select
            allowClear
            loading={departments.isPending}
            style={{ width: 220 }}
            options={departments.data?.map((d) => ({ value: d.id, label: d.name }))}
          />
        </Form.Item>
      </Space>

      <Form.Item
        label="Link tài liệu kế hoạch"
        name="planDocumentUrl"
        extra="Link Google Drive / Docs. Nhớ mở quyền xem cho BCN"
        rules={[
          { max: 500, message: "Tối đa 500 ký tự" },
          // Cùng regex với @Pattern bên ProposalRequest
          { pattern: /^https?:\/\/\S+$/, message: "Link phải bắt đầu bằng http:// hoặc https://" },
        ]}
      >
        <Input placeholder="https://docs.google.com/..." />
      </Form.Item>

      <Space>
        <Button htmlType="submit" loading={saving}>
          Lưu nháp
        </Button>
        <Button
          type="primary"
          loading={saving}
          // validateFields: chạy rules như khi submit, trả về giá trị nếu hợp lệ (sai thì ném lỗi và form tự tô đỏ)
          onClick={() => form.validateFields().then((values) => onSave(toRequest(values), true), () => {})}
        >
          Lưu và gửi BCN
        </Button>
      </Space>
    </Form>
  );
}
