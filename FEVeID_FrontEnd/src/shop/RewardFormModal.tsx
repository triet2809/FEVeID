import { Form, Input, InputNumber, Modal } from "antd";
import type { RewardRequest, RewardResponse } from "../api/types";
import { createReward, updateReward } from "./shopApi";
import { useShopMutation } from "./shopQueries";

type Props = {
  termId: number;
  reward?: RewardResponse; // có = sửa, không có = thêm mới
  open: boolean;
  onClose: () => void;
};

// Thêm/sửa phần quà (requirements 11.4). Luật kiểm tra giống RewardRequest bên backend;
// backend vẫn kiểm tra lại (trùng tên trong kỳ, số lượng < số đã đổi → 409) và lỗi hiện bằng message
export function RewardFormModal({ termId, reward, open, onClose }: Props) {
  const [form] = Form.useForm<RewardRequest>();
  const save = useShopMutation(
    (request: RewardRequest) =>
      reward ? updateReward(reward.id, request) : createReward(termId, request),
    reward ? "Đã lưu phần quà" : "Đã thêm phần quà",
    onClose,
  );

  return (
    <Modal
      title={reward ? `Sửa: ${reward.name}` : "Thêm phần quà"}
      open={open}
      okText="Lưu"
      cancelText="Đóng"
      confirmLoading={save.isPending}
      onOk={() => form.submit()}
      onCancel={onClose}
      destroyOnHidden // đóng là bỏ form → mở lại cho món khác thì initialValues mới được dùng
    >
      <Form
        form={form}
        layout="vertical"
        // Sửa: điền sẵn giá trị hiện tại. initialValues chỉ đọc lúc form được tạo (vì vậy cần destroyOnHidden)
        initialValues={reward ?? { quantity: 1 }}
        onFinish={(values) => save.mutate(values)}
      >
        <Form.Item
          name="name"
          label="Tên quà"
          rules={[{ required: true, whitespace: true, message: "Nhập tên quà" }, { max: 200 }]}
        >
          <Input placeholder="vd: Áo CLB 2026" />
        </Form.Item>
        <Form.Item name="description" label="Mô tả" rules={[{ max: 2000 }]}>
          <Input.TextArea rows={3} placeholder="Size, màu, cách nhận..." />
        </Form.Item>
        <Form.Item
          name="pointCost"
          label="Số điểm"
          rules={[{ required: true, message: "Nhập số điểm" }]}
          extra={reward && reward.redeemedCount > 0 ? "Đổi giá chỉ áp dụng cho lượt đổi sau; lượt đã đổi giữ nguyên số điểm đã trừ" : undefined}
        >
          <InputNumber min={1} max={10000} precision={0} style={{ width: "100%" }} />
        </Form.Item>
        <Form.Item
          name="quantity"
          label="Số lượng"
          rules={[{ required: true, message: "Nhập số lượng" }]}
          extra={reward ? `Đã có ${reward.redeemedCount} lượt đổi: không được nhỏ hơn số này` : undefined}
        >
          <InputNumber min={reward?.redeemedCount ?? 0} max={10000} precision={0} style={{ width: "100%" }} />
        </Form.Item>
        <Form.Item name="limitPerMember" label="Giới hạn mỗi người" extra="Để trống = không giới hạn">
          <InputNumber min={1} max={10000} precision={0} style={{ width: "100%" }} />
        </Form.Item>
      </Form>
    </Modal>
  );
}
