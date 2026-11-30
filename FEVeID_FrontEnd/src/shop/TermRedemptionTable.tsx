import { DownloadOutlined } from "@ant-design/icons";
import { Alert, App, Button, Flex, Popconfirm, Segmented, Table, Tag, Typography } from "antd";
import type { TableColumnsType } from "antd";
import { useState } from "react";
import { errorMessage } from "../api/client";
import type { RedemptionResponse, RedemptionStatus } from "../api/types";
import { formatDateTime } from "../lib/time";
import { cancelRedemption, deliverRedemption, exportTermRedemptions } from "./shopApi";
import { useShopMutation, useTermRedemptions } from "./shopQueries";
import { REDEMPTION_STATUS_TAGS } from "./shopLabels";

type Filter = RedemptionStatus | "ALL";

// Đăng ký nhận quà của một kỳ cho HR/BCN: chuẩn bị quà (xuất CSV) + trao ở buổi tổng kết (requirements 11.4)
export function TermRedemptionTable({ termId }: { termId: number }) {
  const { modal, message } = App.useApp();
  // Mặc định chỉ hiện "Chờ nhận": đúng danh sách cần trao ở buổi tổng kết
  const [filter, setFilter] = useState<Filter>("RESERVED");
  const redemptions = useTermRedemptions(termId, filter === "ALL" ? undefined : filter);
  const [exporting, setExporting] = useState(false);

  const deliver = useShopMutation((id: number) => deliverRedemption(id), "Đã đánh dấu trao quà");
  const cancel = useShopMutation((id: number) => cancelRedemption(id), "Đã hủy và hoàn điểm");

  // Hủy giúp là thao tác hoàn điểm → luôn hỏi lại, nói rõ điểm về cho ai
  const requestCancel = (row: RedemptionResponse) =>
    modal.confirm({
      title: `Hủy lượt đổi "${row.rewardName}" của ${row.memberName}?`,
      content: `Hoàn ${row.pointsSpent} điểm kỳ ${row.termName} cho ${row.memberName}. Dùng khi người đó không nhận quà.`,
      okText: "Hủy và hoàn điểm",
      okButtonProps: { danger: true },
      cancelText: "Không",
      onOk: () => cancel.mutate(row.id),
    });

  async function handleExport() {
    setExporting(true);
    try {
      await exportTermRedemptions(termId);
    } catch (err) {
      message.error(errorMessage(err));
    } finally {
      setExporting(false);
    }
  }

  const columns: TableColumnsType<RedemptionResponse> = [
    { title: "Quà", dataIndex: "rewardName" },
    { title: "Người đổi", dataIndex: "memberName" },
    { title: "Điểm", dataIndex: "pointsSpent", align: "right" },
    { title: "Lúc đổi", dataIndex: "createdAt", render: (iso: string) => formatDateTime(iso) },
    {
      title: "Trạng thái",
      dataIndex: "status",
      render: (_, row) => (
        <Tag color={REDEMPTION_STATUS_TAGS[row.status].color}>{REDEMPTION_STATUS_TAGS[row.status].label}</Tag>
      ),
    },
    {
      // Đã trao: ai trao, lúc nào. Đã hủy: ai hủy (trống = tự hủy)
      title: "Ghi chú",
      key: "note",
      render: (_, row) => {
        if (row.status === "DELIVERED") return `${row.deliveredByName} trao lúc ${formatDateTime(row.deliveredAt)}`;
        if (row.status === "CANCELLED") return row.cancelledByName ? `${row.cancelledByName} hủy giúp` : "Tự hủy";
        return "—";
      },
    },
    {
      title: "Thao tác",
      key: "actions",
      render: (_, row) =>
        row.status === "RESERVED" ? (
          <Flex gap={4}>
            <Popconfirm
              title={`Trao "${row.rewardName}" cho ${row.memberName}?`}
              okText="Đã trao"
              cancelText="Không"
              onConfirm={() => deliver.mutate(row.id)}
            >
              <Button size="small" type="primary" loading={deliver.isPending && deliver.variables === row.id}>
                Đã trao
              </Button>
            </Popconfirm>
            <Button
              size="small"
              danger
              loading={cancel.isPending && cancel.variables === row.id}
              onClick={() => requestCancel(row)}
            >
              Hủy giúp
            </Button>
          </Flex>
        ) : null,
    },
  ];

  return (
    <Flex vertical gap={12}>
      <Flex justify="space-between" align="center" wrap gap={8}>
        <Segmented<Filter>
          value={filter}
          onChange={setFilter}
          options={[
            { value: "RESERVED", label: "Chờ nhận" },
            { value: "DELIVERED", label: "Đã trao" },
            { value: "CANCELLED", label: "Đã hủy" },
            { value: "ALL", label: "Tất cả" },
          ]}
        />
        <Button icon={<DownloadOutlined />} loading={exporting} onClick={handleExport}>
          Xuất CSV (chờ nhận + đã trao)
        </Button>
      </Flex>
      {redemptions.isError && <Alert type="error" title={errorMessage(redemptions.error)} />}
      {redemptions.isSuccess && (
        <Typography.Text type="secondary">{redemptions.data.length} lượt</Typography.Text>
      )}
      <Table
        rowKey="id"
        columns={columns}
        dataSource={redemptions.data}
        loading={redemptions.isPending}
        pagination={{ pageSize: 50, hideOnSinglePage: true }}
        scroll={{ x: "max-content" }}
        locale={{ emptyText: "Không có lượt đổi quà nào" }}
      />
    </Flex>
  );
}
