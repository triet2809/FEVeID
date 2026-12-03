import { Form, Input, Modal } from "antd";
import type { DepartmentRequest, DepartmentResponse } from "../api/types";
import { createDepartment, updateDepartment } from "./departmentApi";
import { useDepartmentMutation } from "./departmentQueries";

type DepartmentFormModalProps = {
  department?: Pick<DepartmentResponse, "id" | "name" | "description">; // không có = tạo mới
  open: boolean;
  onClose: () => void;
};

// BCN tạo / sửa ban. rules giống @NotBlank/@Size bên DepartmentRequest; trùng tên → 409 hiện bằng message
export function DepartmentFormModal({ department, open, onClose }: DepartmentFormModalProps) {
  const [form] = Form.useForm<DepartmentRequest>();
  const save = useDepartmentMutation(
    (request: DepartmentRequest) =>
      department ? updateDepartment(department.id, request) : createDepartment(request),
    department ? "Đã lưu thông tin ban" : "Đã tạo ban",
  );

  return (
    <Modal
      title={department ? "Sửa thông tin ban" : "Tạo ban"}
      open={open}
      okText="Lưu"
      cancelText="Hủy"
      confirmLoading={save.isPending}
      onOk={() => form.submit()}
      onCancel={onClose}
      destroyOnHidden
    >
      <Form<DepartmentRequest>
        form={form}
        layout="vertical"
        preserve={false}
        initialValues={department && { name: department.name, description: department.description }}
        onFinish={(values) => save.mutate({ ...values, description: values.description ?? "" }, { onSuccess: onClose })}
      >
        <Form.Item
          label="Tên ban"
          name="name"
          rules={[
            { required: true, whitespace: true, message: "Nhập tên ban" },
            { max: 100, message: "Tối đa 100 ký tự" },
          ]}
        >
          <Input placeholder="Ban Truyền thông" />
        </Form.Item>
        <Form.Item label="Mô tả" name="description" rules={[{ max: 1000, message: "Tối đa 1000 ký tự" }]}>
          <Input.TextArea autoSize={{ minRows: 3, maxRows: 8 }} showCount maxLength={1000} />
        </Form.Item>
      </Form>
    </Modal>
  );
}
