import {
  Alert,
  Button,
  Descriptions,
  Form,
  Input,
  Modal,
  Result,
  Select,
  Space,
  Typography,
} from "antd";
import { useState } from "react";
import type { AccountRole, CreateAccountRequest } from "../api/types";
import { ROLE_LABELS } from "../auth/roles";
import { useCreateAccount } from "./memberQueries";

// Thứ tự hiện trong ô chọn: MEMBER đầu tiên vì gần như mọi tài khoản đều là thành viên thường
const ROLE_OPTIONS = (["MEMBER", "HR", "PRESIDENT"] as const).map((role) => ({
  value: role,
  label: ROLE_LABELS[role],
}));

type Props = {
  open: boolean;
  onClose: () => void;
};

// Bỏ các ký tự dễ đọc nhầm (0/O, 1/l/I) vì HR thường đọc hoặc nhắn tin mật khẩu cho thành viên
const PASSWORD_CHARS =
  "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

// crypto.getRandomValues = nguồn ngẫu nhiên an toàn của trình duyệt (giống SecureRandom), không dùng Math.random
function randomPassword(length = 12): string {
  const values = crypto.getRandomValues(new Uint32Array(length));
  return Array.from(
    values,
    (v) => PASSWORD_CHARS[v % PASSWORD_CHARS.length],
  ).join("");
}

// HR tạo tài khoản cho thành viên mới (POST /api/accounts/register).
// Hai bước trong cùng một hộp thoại: điền form → tạo xong hiện email + mật khẩu ban đầu để HR chép gửi cho thành viên
export function CreateAccountModal({ open, onClose }: Props) {
  const [form] = Form.useForm<CreateAccountRequest>();
  // null = đang ở bước điền form; có giá trị = vừa tạo xong
  const [created, setCreated] = useState<CreateAccountRequest | null>(null);
  const create = useCreateAccount(setCreated);
  // Mật khẩu ngẫu nhiên cho lần mở đầu tiên. useState(hàm): chỉ gọi randomPassword một lần lúc tạo component,
  // không gọi lại mỗi lần vẽ. Các lần sau startNew() tự điền mật khẩu mới
  const [initialPassword] = useState(randomPassword);
  // useWatch: đọc giá trị ô "role" mỗi khi đổi, để hiện cảnh báo khi chọn role có quyền quản trị
  const role = Form.useWatch("role", form);

  // Xóa form + điền sẵn một mật khẩu ngẫu nhiên MỚI (mỗi tài khoản một mật khẩu khác nhau).
  // Form luôn nằm trong hộp thoại (bước 2 chỉ ẩn đi) nên lúc nào gọi cũng được
  const startNew = () => {
    form.resetFields();
    form.setFieldValue("password", randomPassword());
    setCreated(null);
  };

  const close = () => {
    startNew();
    onClose();
  };

  return (
    <Modal
      title="Tạo tài khoản thành viên"
      open={open}
      onCancel={close}
      // Hai bước có nút khác nhau nên tự vẽ footer
      footer={
        created
          ? [
              <Button key="again" onClick={startNew}>
                Tạo tài khoản khác
              </Button>,
              <Button key="close" type="primary" onClick={close}>
                Xong
              </Button>,
            ]
          : [
              <Button key="cancel" onClick={close}>
                Hủy
              </Button>,
              <Button
                key="submit"
                type="primary"
                loading={create.isPending}
                onClick={() => form.submit()}
              >
                Tạo tài khoản
              </Button>,
            ]
      }
    >
      {created && (
        <Result
          status="success"
          title="Đã tạo tài khoản"
          subTitle="Chép thông tin đăng nhập gửi cho thành viên. Mật khẩu này không xem lại được; thành viên nên tự đổi sau lần đăng nhập đầu."
          extra={
            <Descriptions column={1} bordered size="small">
              <Descriptions.Item label="Họ tên">
                {created.fullName}
              </Descriptions.Item>
              <Descriptions.Item label="Email">
                <Typography.Text copyable>{created.email}</Typography.Text>
              </Descriptions.Item>
              <Descriptions.Item label="Vai trò">
                {ROLE_LABELS[created.role ?? "MEMBER"]}
              </Descriptions.Item>
              <Descriptions.Item label="Mật khẩu">
                <Typography.Text copyable code>
                  {created.password}
                </Typography.Text>
              </Descriptions.Item>
            </Descriptions>
          }
        />
      )}

      {/* Luật giống CreateAccountRequest bên backend; backend vẫn kiểm tra lại (vd trùng email → 409).
          Bước 2 chỉ ẩn form (hidden) chứ không gỡ ra, để useForm luôn gắn với một <Form> */}
      <Form
        form={form}
        layout="vertical"
        hidden={created !== null}
        // Giá trị lúc mở form lần đầu; resetFields() cũng trả ô role về MEMBER
        initialValues={{
          role: "MEMBER" satisfies AccountRole,
          password: initialPassword,
        }}
        onFinish={(values) => create.mutate(values)}
      >
        <Form.Item
          name="email"
          label="Email"
          rules={[
            { required: true, message: "Nhập email" },
            { type: "email", message: "Email không đúng định dạng" },
            { max: 255 },
          ]}
        >
          <Input placeholder="vd: an.nguyen@fpt.edu.vn" autoComplete="off" />
        </Form.Item>
        <Form.Item
          name="fullName"
          label="Họ tên"
          rules={[
            { required: true, whitespace: true, message: "Nhập họ tên" },
            { max: 100 },
          ]}
        >
          <Input placeholder="vd: Nguyễn Văn An" />
        </Form.Item>
        <Form.Item
          name="studentCode"
          label="Mã số sinh viên"
          extra="Không bắt buộc"
          rules={[{ max: 20 }]}
        >
          <Input placeholder="vd: SE180001" />
        </Form.Item>
        <Form.Item
          name="role"
          label="Vai trò"
          extra="Gần như mọi tài khoản đều là Thành viên"
        >
          <Select options={ROLE_OPTIONS} />
        </Form.Item>
        {/* Role toàn CLB đổi lại sau chưa có giao diện → nhắc HR kiểm tra kỹ trước khi tạo */}
        {role !== undefined && role !== "MEMBER" && (
          <Alert
            type="warning"
            showIcon
            style={{ marginBottom: 24 }}
            title={
              role === "HR"
                ? "HR quản lý toàn bộ thành viên, tài khoản và điểm."
                : "Ban Chủ nhiệm quản lý sự kiện, các ban và xem mọi thành viên."
            }
          />
        )}
        {/* Form.Item ngoài chỉ để hiện nhãn + lỗi; Form.Item noStyle bên trong mới giữ giá trị "password".
            Phải tách như vậy vì Space.Compact (ô nhập + nút) không phải một ô nhập */}
        <Form.Item
          label="Mật khẩu ban đầu"
          required
          extra="Đã tạo sẵn mật khẩu ngẫu nhiên; sửa tay cũng được"
        >
          <Space.Compact block>
            <Form.Item
              name="password"
              noStyle
              rules={[
                { required: true, message: "Nhập mật khẩu" },
                { min: 6, message: "Mật khẩu ít nhất 6 ký tự" },
                // BCrypt chỉ dùng 72 byte đầu và ném lỗi nếu dài hơn
                { max: 72, message: "Mật khẩu tối đa 72 ký tự" },
              ]}
            >
              <Input autoComplete="off" />
            </Form.Item>
            <Button
              onClick={() => form.setFieldValue("password", randomPassword())}
            >
              Tạo ngẫu nhiên
            </Button>
          </Space.Compact>
        </Form.Item>
      </Form>
    </Modal>
  );
}
