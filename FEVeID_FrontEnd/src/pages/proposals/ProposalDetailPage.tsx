import { useQueryClient } from "@tanstack/react-query";
import { Alert, App, Button, Card, Flex, Popconfirm, Result, Space, Spin, Tag, Typography } from "antd";
import { useState } from "react";
import { Link, useNavigate, useParams } from "react-router";
import { errorMessage, HttpError } from "../../api/client";
import type { ProposalRequest, ProposalResponse } from "../../api/types";
import { ROLE_GROUPS } from "../../auth/roles";
import { useCurrentUser } from "../../auth/useMe";
import { DecisionModal } from "../../proposals/DecisionModal";
import { claimProposal, deleteProposal, submitProposal, updateProposal } from "../../proposals/proposalApi";
import { ProposalDetails, ReviewHistory } from "../../proposals/ProposalDetails";
import { ProposalForm } from "../../proposals/ProposalForm";
import { PROPOSAL_STATUS_TAGS } from "../../proposals/proposalLabels";
import { PROPOSALS_KEY, useProposal, useProposalMutation } from "../../proposals/proposalQueries";

// /app/proposals/:id: người đề xuất (sửa / gửi / xóa nháp) và BCN (nhận duyệt / ra quyết định) dùng chung một trang.
// Backend trả 404 cho người không được xem → hiện "Không tìm thấy"
export function ProposalDetailPage() {
  const id = Number(useParams().id);
  const proposal = useProposal(id);

  if (proposal.isPending) {
    return <Spin size="large" style={{ display: "block", margin: "64px auto" }} />;
  }
  if (proposal.isError) {
    const notFound = proposal.error instanceof HttpError && proposal.error.status === 404;
    return (
      <Result
        status={notFound ? "404" : "error"}
        title={notFound ? "Không tìm thấy đề xuất" : errorMessage(proposal.error)}
        extra={<Link to="/app/proposals">Về đề xuất của tôi</Link>}
      />
    );
  }
  return <ProposalDetail proposal={proposal.data} />;
}

function ProposalDetail({ proposal }: { proposal: ProposalResponse }) {
  const me = useCurrentUser();
  const isReviewer = ROLE_GROUPS.proposalReviewers.includes(me.role);
  const isProposer = proposal.proposerId === me.id;
  const tag = PROPOSAL_STATUS_TAGS[proposal.status];

  return (
    <>
      <Flex align="center" gap={12} wrap>
        <Typography.Title level={3} style={{ margin: 0 }}>
          {proposal.title}
        </Typography.Title>
        <Tag color={tag.color}>{tag.label}</Tag>
      </Flex>
      <Typography.Paragraph type="secondary" style={{ marginTop: 8 }}>
        <Link to={isProposer ? "/app/proposals" : "/app/proposals/review"}>
          ← {isProposer ? "Đề xuất của tôi" : "Danh sách duyệt"}
        </Link>
      </Typography.Paragraph>

      <Flex vertical gap={16}>
        <StatusBanner proposal={proposal} isProposer={isProposer} canSeeEvent={isReviewer || me.role === "HR"} />
        {isReviewer && <ReviewActions proposal={proposal} />}
        {/* editable = người đề xuất + DRAFT/REVISION_REQUIRED (backend tính sẵn) */}
        {proposal.editable ? <EditSection proposal={proposal} /> : <ProposalDetails proposal={proposal} />}
        <Card title="Nhận xét của Ban Chủ nhiệm" size="small">
          <ReviewHistory reviews={proposal.reviews} />
        </Card>
      </Flex>
    </>
  );
}

// Một câu cho biết đề xuất đang ở đâu và người xem cần làm gì tiếp
function StatusBanner({
  proposal,
  isProposer,
  canSeeEvent,
}: {
  proposal: ProposalResponse;
  isProposer: boolean;
  canSeeEvent: boolean;
}) {
  const lastFeedback = proposal.reviews.at(-1)?.feedback;
  switch (proposal.status) {
    case "DRAFT":
      return <Alert type="info" showIcon title="Bản nháp: chỉ bạn thấy. Điền đủ các mục * rồi gửi Ban Chủ nhiệm." />;
    case "SUBMITTED":
      return <Alert type="info" showIcon title="Đã gửi, đang chờ Ban Chủ nhiệm nhận duyệt." />;
    case "UNDER_REVIEW":
      return <Alert type="info" showIcon title={`${proposal.reviewerName} đang xem xét đề xuất.`} />;
    case "REVISION_REQUIRED":
      return (
        <Alert
          type="warning"
          showIcon
          title={isProposer ? "Ban Chủ nhiệm yêu cầu chỉnh sửa. Sửa theo nhận xét rồi gửi lại." : "Đang chờ người gửi chỉnh sửa."}
          description={lastFeedback}
        />
      );
    case "REJECTED":
      return <Alert type="error" showIcon title="Đề xuất không được duyệt." description={lastFeedback} />;
    case "APPROVED":
      return (
        <Alert
          type="success"
          showIcon
          title="Đề xuất đã được duyệt."
          description={
            proposal.eventId == null ? (
              "Bản nháp sự kiện tạo từ đề xuất này đã bị xóa."
            ) : canSeeEvent ? (
              <Link to={`/app/events/${proposal.eventId}`}>Mở bản nháp sự kiện để lập lịch và công bố</Link>
            ) : (
              "CLB đã tạo bản nháp sự kiện, bạn là người phụ trách. Ban Chủ nhiệm sẽ hoàn thiện và công bố."
            )
          }
        />
      );
  }
}

// BCN: SUBMITTED → nút "Nhận duyệt"; UNDER_REVIEW → nút "Ra quyết định" (mở modal)
function ReviewActions({ proposal }: { proposal: ProposalResponse }) {
  const [deciding, setDeciding] = useState(false);
  const claim = useProposalMutation(claimProposal, "Đã nhận duyệt");

  if (proposal.status === "SUBMITTED") {
    return (
      <Space>
        <Button type="primary" loading={claim.isPending} onClick={() => claim.mutate(proposal.id)}>
          Nhận duyệt
        </Button>
        <Typography.Text type="secondary">Người đề xuất sẽ thấy đề xuất đang được xem xét.</Typography.Text>
      </Space>
    );
  }
  if (proposal.status === "UNDER_REVIEW") {
    return (
      <>
        <Space>
          <Button type="primary" onClick={() => setDeciding(true)}>
            Ra quyết định
          </Button>
        </Space>
        <DecisionModal proposal={proposal} open={deciding} onClose={() => setDeciding(false)} />
      </>
    );
  }
  return null;
}

// Người đề xuất sửa / gửi / xóa bản nháp
function EditSection({ proposal }: { proposal: ProposalResponse }) {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { message } = App.useApp();
  const update = useProposalMutation(
    (request: ProposalRequest) => updateProposal(proposal.id, request),
    "Đã lưu",
  );
  const submit = useProposalMutation(submitProposal, "Đã gửi đề xuất cho Ban Chủ nhiệm");
  const [deleting, setDeleting] = useState(false);

  const save = (request: ProposalRequest, andSubmit: boolean) =>
    update.mutate(request, {
      onSuccess: () => {
        if (andSubmit) {
          submit.mutate(proposal.id);
        }
      },
    });

  const remove = async () => {
    setDeleting(true);
    try {
      await deleteProposal(proposal.id);
      queryClient.removeQueries({ queryKey: [...PROPOSALS_KEY, proposal.id] });
      queryClient.invalidateQueries({ queryKey: PROPOSALS_KEY });
      message.success("Đã xóa bản nháp");
      navigate("/app/proposals");
    } catch (err) {
      message.error(errorMessage(err));
      setDeleting(false);
    }
  };

  return (
    <Card
      title={proposal.status === "DRAFT" ? "Soạn đề xuất" : "Chỉnh sửa theo nhận xét"}
      extra={
        proposal.status === "DRAFT" && (
          <Popconfirm title="Xóa bản nháp này?" okText="Xóa" cancelText="Không" onConfirm={remove}>
            <Button danger loading={deleting}>
              Xóa nháp
            </Button>
          </Popconfirm>
        )
      }
    >
      <ProposalForm proposal={proposal} saving={update.isPending || submit.isPending} onSave={save} />
    </Card>
  );
}
