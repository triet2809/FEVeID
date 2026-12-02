import { useMutation } from "@tanstack/react-query";
import { App, Card, Typography } from "antd";
import { useNavigate } from "react-router";
import { errorMessage } from "../../api/client";
import type { ProposalRequest } from "../../api/types";
import { createProposal, submitProposal } from "../../proposals/proposalApi";
import { ProposalForm } from "../../proposals/ProposalForm";
import { useProposalMutation } from "../../proposals/proposalQueries";

// /app/proposals/new. Tạo xong (nháp hoặc đã gửi) → sang trang chi tiết
export function ProposalCreatePage() {
  const navigate = useNavigate();
  const { message } = App.useApp();
  const create = useMutation({ mutationFn: createProposal });
  const submit = useProposalMutation(submitProposal, "Đã gửi đề xuất cho Ban Chủ nhiệm");

  const save = (request: ProposalRequest, andSubmit: boolean) =>
    create.mutate(request, {
      onSuccess: (created) => {
        if (!andSubmit) {
          message.success("Đã lưu bản nháp");
          navigate(`/app/proposals/${created.id}`);
          return;
        }
        // Gửi thiếu mục (400) thì bản nháp vẫn đã lưu → vẫn sang trang chi tiết để điền tiếp
        submit.mutate(created.id, { onSettled: () => navigate(`/app/proposals/${created.id}`) });
      },
      onError: (err) => message.error(errorMessage(err)),
    });

  return (
    <>
      <Typography.Title level={3}>Tạo đề xuất sự kiện</Typography.Title>
      <Card>
        <ProposalForm saving={create.isPending || submit.isPending} onSave={save} />
      </Card>
    </>
  );
}
