import { Checkbox, Form, Input, Modal, Radio, Select, Typography } from "antd";
import type { CreateNotificationRequest, SentNotificationResponse } from "../api/types";
import { describeAudience } from "./notificationLabels";
import { useDepartments, useSaveNotification, type PosterInfo } from "./notificationQueries";

type Props = {
  poster: PosterInfo;
  notification?: SentNotificationResponse; // có = sửa, không có = đăng mới
  open: boolean;
  onClose: () => void;
};

type FormValues = {
  scope: "CLUB" | "DEPARTMENT";
  departmentIds?: number[];
  title: string;
  body: string;
  link?: string;
  important?: boolean;
};

// Giống @Pattern ở CreateNotificationRequest: phải bắt đầu bằng đúng một dấu "/" (chặn "https://...", "//host")
const INTERNAL_LINK = /^\/(?![/\\]).*$/;

// Đăng/sửa thông báo (requirements 3.2, 5.5). BCN chọn Toàn CLB hoặc một/nhiều ban; Trưởng/Phó ban chỉ đăng cho ban mình.
// Khi sửa chỉ đổi được tiêu đề, nội dung, đường dẫn, cờ quan trọng (người nhận đã chốt lúc đăng)
export function NotificationFormModal({ poster, notification, open, onClose }: Props) {
  const [form] = Form.useForm<FormValues>();
  const editing = notification !== undefined;
  const scope = Form.useWatch("scope", form);
  const departments = useDepartments(open && poster.isPresident && !editing);
  const save = useSaveNotification(onClose);

  function submit(values: FormValues) {
    const common = {
      title: values.title,
      body: values.body,
      link: values.link?.trim() || undefined,
      important: values.important ?? false,
    };
    if (editing) {
      save.mutate({ id: notification.id, request: common });
      return;
    }
    // Trưởng/Phó ban: backend chỉ nhận đúng [ban của mình]; id lấy từ chức vụ thật, không từ ô nhập.
    // Form của Trưởng/Phó ban không có ô "scope" mà onFinish chỉ trả giá trị của ô có Form.Item name
    // (initialValues của ô không tồn tại bị bỏ) → values.scope là undefined, phải tự điền DEPARTMENT
    const scope = poster.isPresident ? values.scope : "DEPARTMENT";
    const request: CreateNotificationRequest = {
      ...common,
      scope,
      departmentIds:
        scope === "CLUB" ? [] : poster.isPresident ? (values.departmentIds ?? []) : [poster.managedDepartment!.id],
    };
    save.mutate({ request });
  }

  const initialValues: Partial<FormValues> = notification
    ? {
        title: notification.title,
        body: notification.body,
        link: notification.link,
        important: notification.important,
      }
    : { scope: poster.isPresident ? "CLUB" : "DEPARTMENT", important: false };

  return (
    <Modal
      title={editing ? "Sửa thông báo" : "Đăng thông báo"}
      open={open}
      okText={editing ? "Lưu" : "Đăng"}
      cancelText="Đóng"
      confirmLoading={save.isPending}
      onOk={() => form.submit()}
      onCancel={onClose}
      destroyOnHidden
    >
      <Form form={form} layout="vertical" initialValues={initialValues} onFinish={submit}>
        {editing ? (
          <Form.Item label="Gửi tới" extra="Người nhận đã chốt lúc đăng, không đổi được">
            <Typography.Text>{describeAudience(notification.scope, notification.departmentNames)}</Typography.Text>
          </Form.Item>
        ) : poster.isPresident ? (
          <>
            <Form.Item name="scope" label="Gửi tới">
              <Radio.Group
                options={[
                  { value: "CLUB", label: "Toàn CLB" },
                  { value: "DEPARTMENT", label: "Theo ban" },
                ]}
              />
            </Form.Item>
            {scope === "DEPARTMENT" && (
              <Form.Item
                name="departmentIds"
                label="Chọn ban"
                rules={[{ required: true, type: "array", min: 1, message: "Chọn ít nhất một ban" }]}
              >
                <Select
                  mode="multiple"
                  placeholder="Chọn một hoặc nhiều ban"
                  loading={departments.isPending}
                  options={(departments.data ?? []).map((d) => ({ value: d.id, label: d.name }))}
                />
              </Form.Item>
            )}
          </>
        ) : (
          <Form.Item label="Gửi tới" extra="Trưởng/Phó ban chỉ đăng được cho ban của mình">
            <Typography.Text>{poster.managedDepartment?.name}</Typography.Text>
          </Form.Item>
        )}

        <Form.Item
          name="title"
          label="Tiêu đề"
          rules={[{ required: true, whitespace: true, message: "Nhập tiêu đề" }, { max: 200, message: "Tối đa 200 ký tự" }]}
        >
          <Input />
        </Form.Item>
        <Form.Item
          name="body"
          label="Nội dung"
          rules={[{ required: true, whitespace: true, message: "Nhập nội dung" }, { max: 5000, message: "Tối đa 5000 ký tự" }]}
        >
          <Input.TextArea rows={5} showCount maxLength={5000} />
        </Form.Item>
        <Form.Item
          name="link"
          label="Đường dẫn (không bắt buộc)"
          extra="Bấm vào thông báo sẽ mở trang này, vd /app/events/5 hoặc /events/5"
          rules={[
            { pattern: INTERNAL_LINK, message: "Phải bắt đầu bằng một dấu /, vd /app/shop" },
            { max: 300, message: "Tối đa 300 ký tự" },
          ]}
        >
          <Input placeholder="/app/..." />
        </Form.Item>
        <Form.Item
          name="important"
          valuePropName="checked"
          extra={
            editing
              ? "Sửa không gửi lại email"
              : "Gửi thêm email tới mọi người nhận (dùng cho tin cần mọi người đọc, đừng lạm dụng)"
          }
        >
          <Checkbox>Quan trọng</Checkbox>
        </Form.Item>
      </Form>
    </Modal>
  );
}
