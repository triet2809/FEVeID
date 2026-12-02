import { PlusOutlined } from "@ant-design/icons";
import { Alert, Button, Flex, Table, Tag, Typography } from "antd";
import type { TableColumnsType } from "antd";
import { Link } from "react-router";
import { errorMessage } from "../../api/client";
import type { ProposalSummaryResponse } from "../../api/types";
import { formatDateTime } from "../../lib/time";
import { PROPOSAL_STATUS_TAGS } from "../../proposals/proposalLabels";
import { useMyProposals } from "../../proposals/proposalQueries";

// /app/proposals (mọi thành viên): đề xuất của tôi, gồm cả bản nháp (requirements 2.5)
export function MyProposalsPage() {
  const proposals = useMyProposals();

  const columns: TableColumnsType<ProposalSummaryResponse> = [
    {
      title: "Tên sự kiện",
      dataIndex: "title",
      render: (title: string, row) => <Link to={`/app/proposals/${row.id}`}>{title}</Link>,
    },
    {
      title: "Trạng thái",
      dataIndex: "status",
      width: 150,
      render: (_, row) => {
        const tag = PROPOSAL_STATUS_TAGS[row.status];
        return <Tag color={tag.color}>{tag.label}</Tag>;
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
      <Flex justify="space-between" align="center" wrap gap={8}>
        <Typography.Title level={3}>Đề xuất sự kiện</Typography.Title>
        <Link to="/app/proposals/new">
          <Button type="primary" icon={<PlusOutlined />}>
            Tạo đề xuất
          </Button>
        </Link>
      </Flex>
      <Typography.Paragraph type="secondary">
        Có ý tưởng sự kiện? Soạn kế hoạch rồi gửi Ban Chủ nhiệm duyệt. Được duyệt thì CLB tạo sự kiện và bạn là người
        phụ trách.
      </Typography.Paragraph>
      {proposals.isError && <Alert type="error" showIcon title={errorMessage(proposals.error)} />}
      <Table
        rowKey="id"
        columns={columns}
        dataSource={proposals.data}
        loading={proposals.isPending}
        pagination={false}
        locale={{ emptyText: "Bạn chưa có đề xuất nào" }}
        scroll={{ x: 640 }}
      />
    </>
  );
}
