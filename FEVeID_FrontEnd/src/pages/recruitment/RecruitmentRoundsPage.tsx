import { PlusOutlined } from "@ant-design/icons";
import { Alert, Button, Flex, Popconfirm, Space, Table, Tag, Typography } from "antd";
import type { TableColumnsType } from "antd";
import { useState } from "react";
import { Link } from "react-router";
import { errorMessage } from "../../api/client";
import type { RoundResponse } from "../../api/types";
import { formatDateTime } from "../../lib/time";
import { changeRoundOpen, deleteRound } from "../../recruitment/recruitmentApi";
import { roundState } from "../../recruitment/recruitmentLabels";
import { useRecruitmentAccess, useRecruitmentMutation, useRounds } from "../../recruitment/recruitmentQueries";
import { RoundFormModal } from "../../recruitment/RoundFormModal";

// /app/recruitment: các đợt tuyển CTV (requirements 4.2). HR/BCN tạo / sửa / mở-đóng / xóa;
// Trưởng/Phó ban chỉ xem để vào danh sách đơn của ban mình
export function RecruitmentRoundsPage() {
  const access = useRecruitmentAccess();
  const rounds = useRounds();
  // undefined = modal đóng; null = tạo mới; có giá trị = đang sửa đợt đó
  const [editing, setEditing] = useState<RoundResponse | null | undefined>(undefined);
  const toggle = useRecruitmentMutation(
    (vars: { id: number; open: boolean }) => changeRoundOpen(vars.id, vars.open),
    "Đã cập nhật trạng thái đợt tuyển",
  );
  const remove = useRecruitmentMutation(deleteRound, "Đã xóa đợt tuyển");

  const columns: TableColumnsType<RoundResponse> = [
    {
      title: "Đợt tuyển",
      dataIndex: "name",
      render: (name: string, row) => <Link to={`/app/recruitment/rounds/${row.id}`}>{name}</Link>,
    },
    {
      title: "Nhận đơn",
      width: 260,
      render: (_, row) => `${formatDateTime(row.opensAt)} – ${formatDateTime(row.closesAt)}`,
    },
    {
      title: "Ban",
      dataIndex: "departments",
      render: (_, row) => row.departments.map((d) => <Tag key={d.id}>{d.name}</Tag>),
    },
    {
      title: "Trạng thái",
      width: 200,
      render: (_, row) => {
        const state = roundState(row);
        return <Tag color={state.color}>{state.label}</Tag>;
      },
    },
  ];

  // Số đơn là tổng cả CLB, Trưởng/Phó ban xem thì dễ hiểu nhầm là của ban mình → chỉ HR/BCN thấy
  if (access.canManage) {
    columns.push({ title: "Số đơn", dataIndex: "applicationCount", width: 90, align: "right" });
    columns.push({
      title: "",
      width: 220,
      render: (_, row) => (
        <Space>
          <Button
            size="small"
            type={row.open ? "default" : "primary"}
            loading={toggle.isPending && toggle.variables?.id === row.id}
            onClick={() => toggle.mutate({ id: row.id, open: !row.open })}
          >
            {row.open ? "Đóng" : "Mở"}
          </Button>
          <Button size="small" onClick={() => setEditing(row)}>
            Sửa
          </Button>
          {/* Backend chỉ cho xóa khi chưa có đơn: ẩn luôn nút cho gọn */}
          {row.applicationCount === 0 && (
            <Popconfirm title="Xóa đợt tuyển này?" okText="Xóa" cancelText="Không" onConfirm={() => remove.mutate(row.id)}>
              <Button size="small" danger>
                Xóa
              </Button>
            </Popconfirm>
          )}
        </Space>
      ),
    });
  }

  return (
    <>
      <Flex justify="space-between" align="center" wrap gap={12} style={{ marginBottom: 16 }}>
        <Typography.Title level={3} style={{ margin: 0 }}>
          Tuyển CTV
        </Typography.Title>
        {access.canManage && (
          <Button type="primary" icon={<PlusOutlined />} onClick={() => setEditing(null)}>
            Tạo đợt tuyển
          </Button>
        )}
      </Flex>
      {access.canManage ? (
        <Typography.Paragraph type="secondary">
          Cùng lúc chỉ một đợt được mở. Đợt đang mở hiện ở trang công khai <Link to="/recruitment">/recruitment</Link>,
          khách nộp đơn được khi đang trong thời gian nhận đơn.
        </Typography.Paragraph>
      ) : (
        <Typography.Paragraph type="secondary">
          Bạn xem được đơn ứng tuyển vào {access.managedDepartment?.name}.
        </Typography.Paragraph>
      )}
      {rounds.isError && <Alert type="error" showIcon title={errorMessage(rounds.error)} />}
      <Table
        rowKey="id"
        columns={columns}
        dataSource={rounds.data}
        loading={rounds.isPending}
        pagination={{ pageSize: 20, hideOnSinglePage: true }}
        locale={{ emptyText: "Chưa có đợt tuyển nào" }}
        scroll={{ x: 1000 }}
      />
      <RoundFormModal round={editing ?? undefined} open={editing !== undefined} onClose={() => setEditing(undefined)} />
    </>
  );
}
