import { useMutation } from "@tanstack/react-query";
import { App, Button, Card, Form, Input } from "antd";
import { errorMessage } from "../api/client";
import type { ChangePasswordRequest } from "../api/types";
import { changePassword } from "./authApi";

// Giá trị trong form có thêm ô "nhập lại" (chỉ kiểm tra ở trình duyệt, không gửi lên backend)
type FormValues = ChangePasswordRequest & { confirmPassword: string };

// Đổi mật khẩu của chính mình (PUT /api/accounts/me/password). Nằm trong trang Hồ sơ.
// Không cần làm mới cache nào: đổi mật khẩu không đổi dữ liệu nào đang hiển thị
export function ChangePasswordForm() {
  const [form] = Form.useForm<FormValues>();
  const { message } = App.useApp();

  const change = useMutation({
    mutationFn: changePassword,
    onSuccess: () => {
      form.resetFields();
      message.success("Đã đổi mật khẩu");
    },
    // vd 400 "Mật khẩu hiện tại không đúng", "Mật khẩu mới phải khác mật khẩu hiện tại"
    onError: (err) => message.error(errorMessage(err)),
  });

  return (
    <Card title="Đổi mật khẩu" style={{ maxWidth: 480 }}>
      {/* autoComplete current-password / new-password: trình quản lý mật khẩu của trình duyệt
          biết ô nào là mật khẩu cũ, ô nào là mật khẩu mới để gợi ý và lưu lại cho đúng */}
      <Form
        form={form}
        layout="vertical"
        onFinish={({ currentPassword, newPassword }) =>
          change.mutate({ currentPassword, newPassword })
        }
      >
        <Form.Item
          name="currentPassword"
          label="Mật khẩu hiện tại"
          rules={[{ required: true, message: "Nhập mật khẩu hiện tại" }]}
        >
          <Input.Password autoComplete="current-password" />
        </Form.Item>
        {/* Luật giống ChangePasswordRequest bên backend (8–72 ký tự) */}
        <Form.Item
          name="newPassword"
          label="Mật khẩu mới"
          rules={[
            { required: true, message: "Nhập mật khẩu mới" },
            { min: 8, message: "Mật khẩu mới ít nhất 8 ký tự" },
            { max: 72, message: "Mật khẩu mới tối đa 72 ký tự" },
          ]}
        >
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        {/* dependencies: sửa ô "Mật khẩu mới" thì ô này tự kiểm tra lại */}
        <Form.Item
          name="confirmPassword"
          label="Nhập lại mật khẩu mới"
          dependencies={["newPassword"]}
          rules={[
            { required: true, message: "Nhập lại mật khẩu mới" },
            ({ getFieldValue }) => ({
              validator: (_, value) =>
                !value || value === getFieldValue("newPassword")
                  ? Promise.resolve()
                  : Promise.reject(new Error("Mật khẩu nhập lại không khớp")),
            }),
          ]}
        >
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        <Button type="primary" htmlType="submit" loading={change.isPending}>
          Đổi mật khẩu
        </Button>
      </Form>
    </Card>
  );
}
