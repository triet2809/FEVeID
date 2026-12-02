import { Alert, Form, Input, Modal, Radio } from "antd";
import type { ProposalDecision, ProposalDecisionRequest, ProposalResponse } from "../api/types";
import { decideProposal } from "./proposalApi";
import { PROPOSAL_DECISION_LABELS } from "./proposalLabels";
import { useProposalMutation } from "./proposalQueries";

type DecisionModalProps = {
  proposal: ProposalResponse;
  open: boolean;
  onClose: () => void;
};

const DECISIONS: ProposalDecision[] = ["APPROVED", "REVISION_REQUIRED", "REJECTED"];

// BCN ra quyết định cho đề xuất đang UNDER_REVIEW. Nhận xét bắt buộc khi từ chối / yêu cầu sửa
// (cùng luật với ProposalDecisionRequest.isFeedbackPresentWhenNeeded)
export function DecisionModal({ proposal, open, onClose }: DecisionModalProps) {
  const [form] = Form.useForm<ProposalDecisionRequest>();
  const decide = useProposalMutation(
    (request: ProposalDecisionRequest) => decideProposal(proposal.id, request),
    (saved) =>
      saved.status === "APPROVED"
        ? "Đã duyệt. Bản nháp sự kiện đã được tạo"
        : saved.status === "REJECTED"
          ? "Đã từ chối đề xuất"
          : "Đã yêu cầu người gửi chỉnh sửa",
  );
  // useWatch: đọc giá trị ô đang chọn để đổi câu nhắc / luật bắt buộc ngay khi người dùng bấm
  const decision = Form.useWatch("decision", form);

  return (
    <Modal
      title={`Quyết định: ${proposal.title}`}
      open={open}
      okText="Xác nhận"
      cancelText="Hủy"
      confirmLoading={decide.isPending}
      onOk={() => form.submit()}
      onCancel={onClose}
      destroyOnHidden
    >
      <Form<ProposalDecisionRequest>
        form={form}
        layout="vertical"
        preserve={false}
        onFinish={(values) => decide.mutate(values, { onSuccess: onClose })}
      >
        <Form.Item name="decision" rules={[{ required: true, message: "Chọn quyết định" }]}>
          <Radio.Group
            optionType="button"
            options={DECISIONS.map((value) => ({ value, label: PROPOSAL_DECISION_LABELS[value] }))}
          />
        </Form.Item>
        {decision === "APPROVED" && (
          <Alert
            type="info"
            showIcon
            style={{ marginBottom: 16 }}
            title={`Hệ thống tạo bản nháp sự kiện từ đề xuất, ${proposal.proposerName} là người phụ trách và có sẵn trong team tổ chức.`}
          />
        )}
        <Form.Item
          label="Nhận xét gửi người đề xuất"
          name="feedback"
          rules={[
            { required: decision !== undefined && decision !== "APPROVED", whitespace: true, message: "Nhập nhận xét" },
            { max: 2000, message: "Tối đa 2000 ký tự" },
          ]}
        >
          <Input.TextArea autoSize={{ minRows: 3, maxRows: 8 }} showCount maxLength={2000} />
        </Form.Item>
      </Form>
    </Modal>
  );
}
