import { Alert, Segmented, Table, Tag, Typography } from "antd";
import type { TableColumnsType } from "antd";
import { useState } from "react";
import { Link } from "react-router";
import { errorMessage } from "../../api/client";
import type { ProposalFilter, ProposalSummaryResponse } from "../../api/types";
import { formatDateTime } from "../../lib/time";
import { PROPOSAL_FILTER_LABELS, PROPOSAL_STATUS_TAGS } from "../../proposals/proposalLabels";
import { useProposalsForReview } from "../../proposals/proposalQueries";

const FILTERS = Object.keys(PROPOSAL_FILTER_LABELS) as ProposalFilter[];

// /app/proposals/review (BCN): duyệt Event Proposal (requirements 5.3). Không bao giờ có bản nháp
export function ProposalReviewPage() {
  // Mặc định "Chờ duyệt": đúng việc BCN phải làm
  const [filter, setFilter] = useState<ProposalFilter>("PENDING");
  const proposals = useProposalsForReview(filter);

  const columns: TableColumnsType<ProposalSummaryResponse> = [
    {
      title: "Tên sự kiện",
      dataIndex: "title",
      render: (title: string, row) => <Link to={`/app/proposals/${row.id}`}>{title}</Link>,
    },
    { title: "Người đề xuất", dataIndex: "proposerName", width: 180 },
    {
      title: "Ban",
      dataIndex: "departmentName",
      width: 150,
      render: (name?: string) => name ?? "—",
    },
    {
      title: "Trạng thái",
      dataIndex: "status",
      width: 200,
      render: (_, row) => {
        const tag = PROPOSAL_STATUS_TAGS[row.status];
        return (
          <>
            <Tag color={tag.color}>{tag.label}</Tag>
            {row.status === "UNDER_REVIEW" && (
              <Typography.Text type="secondary">{row.reviewerName}</Typography.Text>
            )}
          </>
        );
      },
    },
    {
      title: "Dự kiến",
      dataIndex: "expectedStartAt",
      width: 150,
      render: (iso?: string) => formatDateTime(iso),
    },
    {
      title: "Gửi lúc",
      dataIndex: "submittedAt",
      width: 150,
      render: (iso?: string) => formatDateTime(iso),
    },
  ];

  return (
    <>
      <Typography.Title level={3}>Duyệt đề xuất sự kiện</Typography.Title>
      <Segmented<ProposalFilter>
        value={filter}
        onChange={setFilter}
        options={FILTERS.map((value) => ({ value, label: PROPOSAL_FILTER_LABELS[value] }))}
        style={{ marginBottom: 16 }}
      />
      {proposals.isError && <Alert type="error" showIcon title={errorMessage(proposals.error)} />}
      <Table
        rowKey="id"
        columns={columns}
        dataSource={proposals.data}
        loading={proposals.isPending}
        pagination={{ pageSize: 20, hideOnSinglePage: true }}
        locale={{ emptyText: "Không có đề xuất nào" }}
        scroll={{ x: 900 }}
      />
    </>
  );
}
