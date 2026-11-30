import { Button, Popconfirm, Table, Tag } from "antd";
import type { TableColumnsType } from "antd";
import type { RedemptionResponse } from "../api/types";
import { formatDateTime } from "../lib/time";
import { cancelRedemption } from "./shopApi";
import { useShopMutation } from "./shopQueries";
import { REDEMPTION_STATUS_TAGS } from "./shopLabels";

type Props = {
  redemptions: RedemptionResponse[] | undefined;
  loading: boolean;
  // Kỳ nào đang mở gian hàng: chỉ hủy được lượt của các kỳ này (backend cũng chặn, 409)
  openTermIds: Set<number>;
};

// "Quà của tôi" (requirements 11.3): mọi kỳ, mới nhất trước (backend đã sắp xếp)
export function MyRedemptionsTable({ redemptions, loading, openTermIds }: Props) {
  const cancel = useShopMutation(
    (id: number) => cancelRedemption(id),
    "Đã hủy, điểm đã được hoàn lại",
  );

  const columns: TableColumnsType<RedemptionResponse> = [
    { title: "Thời gian", dataIndex: "createdAt", render: (iso: string) => formatDateTime(iso) },
    { title: "Kỳ", dataIndex: "termName" },
    { title: "Quà", dataIndex: "rewardName" },
    { title: "Điểm", dataIndex: "pointsSpent", align: "right" },
    {
      title: "Trạng thái",
      dataIndex: "status",
      render: (_, row) => (
        <Tag color={REDEMPTION_STATUS_TAGS[row.status].color}>
          {REDEMPTION_STATUS_TAGS[row.status].label}
        </Tag>
      ),
    },
    {
      title: "",
      key: "actions",
      render: (_, row) =>
        row.status === "RESERVED" && openTermIds.has(row.termId) ? (
          <Popconfirm
            title="Hủy lượt đổi này?"
            description={`Hoàn lại ${row.pointsSpent} điểm của kỳ ${row.termName}.`}
            okText="Hủy lượt đổi"
            okButtonProps={{ danger: true }}
            cancelText="Không"
            onConfirm={() => cancel.mutate(row.id)}
          >
            {/* variables = id đang gửi đi: chỉ dòng đó hiện vòng xoay */}
            <Button size="small" danger loading={cancel.isPending && cancel.variables === row.id}>
              Hủy
            </Button>
          </Popconfirm>
        ) : null,
    },
  ];

  return (
    <Table
      rowKey="id"
      columns={columns}
      dataSource={redemptions}
      loading={loading}
      pagination={{ pageSize: 10, hideOnSinglePage: true }}
      scroll={{ x: "max-content" }}
      locale={{ emptyText: "Bạn chưa đổi quà nào" }}
    />
  );
}
