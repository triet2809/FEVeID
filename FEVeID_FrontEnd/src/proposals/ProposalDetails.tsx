import { Descriptions, Empty, Tag, Timeline, Typography } from "antd";
import type { ProposalResponse, ProposalReviewResponse } from "../api/types";
import { formatVnd } from "../lib/money";
import { formatDateTime } from "../lib/time";
import { PROPOSAL_DECISION_LABELS } from "./proposalLabels";

// Nội dung đề xuất ở dạng chỉ đọc (BCN xem để duyệt; người gửi xem khi đang chờ duyệt / đã có kết quả)
export function ProposalDetails({ proposal }: { proposal: ProposalResponse }) {
  return (
    <Descriptions column={1} bordered size="small" styles={{ label: { width: 180 } }}>
      <Descriptions.Item label="Người đề xuất">
        {proposal.proposerName} <Typography.Text type="secondary">({proposal.proposerEmail})</Typography.Text>
      </Descriptions.Item>
      <Descriptions.Item label="Ban phụ trách">{proposal.departmentName ?? "—"}</Descriptions.Item>
      <Descriptions.Item label="Mục tiêu">
        <MultilineText text={proposal.objective} />
      </Descriptions.Item>
      <Descriptions.Item label="Kế hoạch">
        <MultilineText text={proposal.planDescription} />
      </Descriptions.Item>
      <Descriptions.Item label="Thời gian dự kiến">
        {proposal.expectedStartAt
          ? `${formatDateTime(proposal.expectedStartAt)} → ${formatDateTime(proposal.expectedEndAt)}`
          : "—"}
      </Descriptions.Item>
      <Descriptions.Item label="Địa điểm">{proposal.expectedLocation ?? "—"}</Descriptions.Item>
      <Descriptions.Item label="Quy mô">
        {proposal.expectedParticipants ? `${proposal.expectedParticipants} người` : "—"}
      </Descriptions.Item>
      <Descriptions.Item label="Ngân sách dự kiến">
        {proposal.estimatedBudget != null ? formatVnd(proposal.estimatedBudget) : "—"}
      </Descriptions.Item>
      <Descriptions.Item label="Tài liệu kế hoạch">
        {proposal.planDocumentUrl ? (
          // rel="noreferrer": trang lạ mở ra không điều khiển ngược được tab của mình
          <Typography.Link href={proposal.planDocumentUrl} target="_blank" rel="noreferrer">
            Mở tài liệu
          </Typography.Link>
        ) : (
          "—"
        )}
      </Descriptions.Item>
      <Descriptions.Item label="Gửi lần gần nhất">{formatDateTime(proposal.submittedAt)}</Descriptions.Item>
    </Descriptions>
  );
}

const DECISION_COLORS: Record<ProposalReviewResponse["decision"], string> = {
  APPROVED: "green",
  REJECTED: "red",
  REVISION_REQUIRED: "orange",
};

// Các lần BCN góp ý, cũ trước (đọc như một cuộc trao đổi qua các vòng chỉnh sửa)
export function ReviewHistory({ reviews }: { reviews: ProposalReviewResponse[] }) {
  if (reviews.length === 0) {
    return <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Chưa có nhận xét nào" />;
  }
  return (
    <Timeline
      items={reviews.map((review) => ({
        key: review.id,
        color: DECISION_COLORS[review.decision],
        content: (
          <>
            <Tag color={DECISION_COLORS[review.decision]}>{PROPOSAL_DECISION_LABELS[review.decision]}</Tag>
            <Typography.Text type="secondary">
              {review.reviewerName} · {formatDateTime(review.createdAt)}
            </Typography.Text>
            {review.feedback && <MultilineText text={review.feedback} />}
          </>
        ),
      }))}
    />
  );
}

// Giữ xuống dòng người dùng gõ trong ô nhiều dòng
function MultilineText({ text }: { text?: string }) {
  if (!text) {
    return <>—</>;
  }
  return <Typography.Paragraph style={{ whiteSpace: "pre-wrap", margin: 0 }}>{text}</Typography.Paragraph>;
}
