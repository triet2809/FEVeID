import { PlusOutlined } from "@ant-design/icons";
import { Alert, Button, Flex, Table, Typography } from "antd";
import type { TableColumnsType } from "antd";
import { useState } from "react";
import { Link } from "react-router";
import { errorMessage } from "../../api/client";
import type { DepartmentOverviewResponse } from "../../api/types";
import { ROLE_GROUPS } from "../../auth/roles";
import { useCurrentUser } from "../../auth/useMe";
import { DepartmentFormModal } from "../../departments/DepartmentFormModal";
import { useDepartmentOverview } from "../../departments/departmentQueries";

// /app/departments (HR/BCN): các ban của CLB (requirements 5.1 "quản lý cơ cấu tổ chức").
// BCN tạo / sửa ban; HR vào từng ban để gán / chuyển / rút thành viên
export function DepartmentListPage() {
  const me = useCurrentUser();
  const canEdit = ROLE_GROUPS.departmentEditors.includes(me.role);
  const departments = useDepartmentOverview();
  // undefined = modal đóng; null = tạo mới; có giá trị = đang sửa ban đó
  const [editing, setEditing] = useState<DepartmentOverviewResponse | null | undefined>(undefined);

  const columns: TableColumnsType<DepartmentOverviewResponse> = [
    {
      title: "Ban",
      dataIndex: "name",
      width: 220,
      render: (name: string, row) => <Link to={`/app/departments/${row.id}`}>{name}</Link>,
    },
    {
      title: "Mô tả",
      dataIndex: "description",
      ellipsis: true,
      render: (description?: string) => description ?? "—",
    },
    {
      title: "Trưởng ban",
      dataIndex: "leaderName",
      width: 200,
      render: (name?: string) => name ?? <Typography.Text type="secondary">Chưa có</Typography.Text>,
    },
    { title: "Thành viên", dataIndex: "memberCount", width: 110, align: "right" },
  ];
  if (canEdit) {
    columns.push({
      title: "",
      width: 80,
      render: (_, row) => (
        <Button size="small" onClick={() => setEditing(row)}>
          Sửa
        </Button>
      ),
    });
  }

  return (
    <>
      <Flex justify="space-between" align="center" wrap gap={12} style={{ marginBottom: 16 }}>
        <Typography.Title level={3} style={{ margin: 0 }}>
          Các ban
        </Typography.Title>
        {canEdit && (
          <Button type="primary" icon={<PlusOutlined />} onClick={() => setEditing(null)}>
            Tạo ban
          </Button>
        )}
      </Flex>
      {departments.isError && <Alert type="error" showIcon title={errorMessage(departments.error)} />}
      <Table
        rowKey="id"
        columns={columns}
        dataSource={departments.data}
        loading={departments.isPending}
        pagination={false}
        locale={{ emptyText: "Chưa có ban nào" }}
        scroll={{ x: 800 }}
      />
      <DepartmentFormModal
        department={editing ?? undefined}
        open={editing !== undefined}
        onClose={() => setEditing(undefined)}
      />
    </>
  );
}
