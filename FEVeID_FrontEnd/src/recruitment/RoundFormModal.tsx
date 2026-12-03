import { DatePicker, Form, Input, Modal, Select } from "antd";
import type { Dayjs } from "dayjs";
import type { RoundRequest, RoundResponse } from "../api/types";
import { toIso, toPickerValue } from "../lib/time";
import { useDepartments } from "../notifications/notificationQueries";
import { createRound, updateRound } from "./recruitmentApi";
import { useRecruitmentMutation } from "./recruitmentQueries";

// Giá trị bên trong form: giờ mở + giờ đóng gộp thành 1 ô chọn khoảng (giống ProposalForm)
type FormValues = {
  name: string;
  description?: string;
  period: [Dayjs, Dayjs];
  departmentIds: number[];
};

type RoundFormModalProps = {
  round?: RoundResponse; // không có = tạo mới
  open: boolean;
  onClose: () => void;
};

// HR/BCN tạo / sửa đợt tuyển. Tạo xong đợt ở trạng thái Đóng, mở bằng nút riêng ở danh sách
export function RoundFormModal({ round, open, onClose }: RoundFormModalProps) {
  const [form] = Form.useForm<FormValues>();
  const departments = useDepartments(open);
  const save = useRecruitmentMutation(
    (request: RoundRequest) => (round ? updateRound(round.id, request) : createRound(request)),
    round ? "Đã lưu đợt tuyển" : "Đã tạo đợt tuyển. Bấm Mở để hiện trên trang tuyển CTV",
  );

  const initialValues: Partial<FormValues> | undefined = round && {
    name: round.name,
    description: round.description,
    period: [toPickerValue(round.opensAt)!, toPickerValue(round.closesAt)!],
    departmentIds: round.departments.map((d) => d.id),
  };

  return (
    <Modal
      title={round ? "Sửa đợt tuyển" : "Tạo đợt tuyển"}
      open={open}
      okText="Lưu"
      cancelText="Hủy"
      confirmLoading={save.isPending}
      onOk={() => form.submit()}
      onCancel={onClose}
      destroyOnHidden
      width={640}
    >
      <Form<FormValues>
        form={form}
        layout="vertical"
        preserve={false}
        initialValues={initialValues}
        onFinish={(values) =>
          save.mutate(
            {
              name: values.name,
              description: values.description ?? "",
              opensAt: toIso(values.period[0])!,
              closesAt: toIso(values.period[1])!,
              departmentIds: values.departmentIds,
            },
            { onSuccess: onClose },
          )
        }
      >
        <Form.Item
          label="Tên đợt"
          name="name"
          rules={[
            { required: true, whitespace: true, message: "Nhập tên đợt tuyển" },
            { max: 200, message: "Tối đa 200 ký tự" },
          ]}
        >
          <Input placeholder="Tuyển CTV Fall 2026" />
        </Form.Item>
        <Form.Item
          label="Thời gian nhận đơn"
          name="period"
          rules={[{ required: true, message: "Chọn giờ mở và đóng đơn" }]}
        >
          <DatePicker.RangePicker showTime={{ format: "HH:mm" }} format="DD/MM/YYYY HH:mm" />
        </Form.Item>
        <Form.Item
          label="Các ban đang tuyển"
          name="departmentIds"
          rules={[{ required: true, message: "Chọn ít nhất một ban" }]}
        >
          <Select
            mode="multiple"
            loading={departments.isPending}
            options={departments.data?.map((d) => ({ value: d.id, label: d.name }))}
          />
        </Form.Item>
        <Form.Item
          label="Mô tả (hiện trên trang tuyển CTV)"
          name="description"
          rules={[{ max: 5000, message: "Tối đa 5000 ký tự" }]}
        >
          <Input.TextArea autoSize={{ minRows: 3, maxRows: 10 }} showCount maxLength={5000} />
        </Form.Item>
      </Form>
    </Modal>
  );
}
