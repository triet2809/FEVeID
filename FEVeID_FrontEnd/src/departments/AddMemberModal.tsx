import { Alert, Form, Modal, Select } from "antd";
import type { AssignDepartmentRequest, DepartmentMemberResponse, DepartmentPosition } from "../api/types";
import { POSITION_LABELS } from "../journey/journeyLabels";
import { useMembers } from "../members/memberQueries";
import { assignDepartment } from "./departmentApi";
import { useDepartmentMutation } from "./departmentQueries";

type FormValues = {
  memberId: number;
  position: DepartmentPosition;
};

type AddMemberModalProps = {
  departmentId: number;
  departmentName: string;
  currentMembers: DepartmentMemberResponse[];
  open: boolean;
  onClose: () => void;
};

const POSITIONS = Object.keys(POSITION_LABELS) as DepartmentPosition[];

// HR thêm một thành viên vào ban. Người đang ở ban khác sẽ được CHUYỂN sang (backend đóng ban cũ, mở ban mới)
export function AddMemberModal({ departmentId, departmentName, currentMembers, open, onClose }: AddMemberModalProps) {
  const [form] = Form.useForm<FormValues>();
  const members = useMembers();
  const assign = useDepartmentMutation(
    (values: FormValues) =>
      assignDepartment(values.memberId, { departmentId, position: values.position } satisfies AssignDepartmentRequest),
    `Đã thêm vào ${departmentName}`,
  );

  // Bỏ người đã trong ban này và người đã bị loại (backend cũng chặn người bị loại)
  const inDepartment = new Set(currentMembers.map((m) => m.memberId));
  const options = (members.data ?? [])
    .filter((m) => !inDepartment.has(m.id) && m.memberStatus !== "DISQUALIFIED")
    .map((m) => ({ value: m.id, label: `${m.fullName} (${m.email})` }));
  const hasLeader = currentMembers.some((m) => m.position === "LEADER");

  return (
    <Modal
      title={`Thêm thành viên vào ${departmentName}`}
      open={open}
      okText="Thêm"
      cancelText="Hủy"
      confirmLoading={assign.isPending}
      onOk={() => form.submit()}
      onCancel={onClose}
      destroyOnHidden
    >
      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16 }}
        title="Người đang ở ban khác sẽ được chuyển sang ban này (lịch sử ban cũ vẫn giữ trong Hành trình)."
      />
      <Form<FormValues>
        form={form}
        layout="vertical"
        preserve={false}
        initialValues={{ position: "MEMBER" }}
        onFinish={(values) => assign.mutate(values, { onSuccess: onClose })}
      >
        <Form.Item label="Thành viên" name="memberId" rules={[{ required: true, message: "Chọn thành viên" }]}>
          <Select
            showSearch={{ optionFilterProp: "label" }}
            loading={members.isPending}
            options={options}
            placeholder="Gõ tên hoặc email để tìm"
          />
        </Form.Item>
        <Form.Item label="Chức vụ" name="position" rules={[{ required: true, message: "Chọn chức vụ" }]}>
          <Select
            options={POSITIONS.map((p) => ({
              value: p,
              label: POSITION_LABELS[p],
              // Mỗi ban một trưởng ban: đổi trưởng ban thì hạ người cũ xuống trước
              disabled: p === "LEADER" && hasLeader,
            }))}
          />
        </Form.Item>
      </Form>
    </Modal>
  );
}
