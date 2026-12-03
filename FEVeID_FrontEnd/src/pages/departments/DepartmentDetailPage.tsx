import { UserAddOutlined } from "@ant-design/icons";
import { Alert, Button, Flex, Popconfirm, Result, Select, Spin, Table, Typography } from "antd";
import type { TableColumnsType } from "antd";
import { useState } from "react";
import { Link, useParams } from "react-router";
import { errorMessage, HttpError } from "../../api/client";
import type { DepartmentMemberResponse, DepartmentPosition, DepartmentResponse } from "../../api/types";
import { ROLE_GROUPS } from "../../auth/roles";
import { useCurrentUser } from "../../auth/useMe";
import { AddMemberModal } from "../../departments/AddMemberModal";
import { assignDepartment, removeFromDepartment } from "../../departments/departmentApi";
import { DepartmentFormModal } from "../../departments/DepartmentFormModal";
import { useDepartment, useDepartmentMembers, useDepartmentMutation } from "../../departments/departmentQueries";
import { POSITION_LABELS } from "../../journey/journeyLabels";
import { formatDate } from "../../lib/time";

const POSITIONS = Object.keys(POSITION_LABELS) as DepartmentPosition[];

// /app/departments/:id (HR/BCN): thông tin ban + thành viên hiện tại. BCN sửa thông tin ban;
// HR thêm / đổi chức vụ / rút thành viên (backend: PUT/DELETE /api/members/{id}/department chỉ cho HR)
export function DepartmentDetailPage() {
  const id = Number(useParams().id);
  const department = useDepartment(id);

  if (department.isPending) {
    return <Spin size="large" style={{ display: "block", margin: "64px auto" }} />;
  }
  if (department.isError) {
    const notFound = department.error instanceof HttpError && department.error.status === 404;
    return (
      <Result
        status={notFound ? "404" : "error"}
        title={notFound ? "Không tìm thấy ban" : errorMessage(department.error)}
        extra={<Link to="/app/departments">Về danh sách ban</Link>}
      />
    );
  }
  return <DepartmentDetail department={department.data} />;
}

function DepartmentDetail({ department }: { department: DepartmentResponse }) {
  const me = useCurrentUser();
  const canEdit = ROLE_GROUPS.departmentEditors.includes(me.role);
  const canAssign = ROLE_GROUPS.membershipEditors.includes(me.role);
  const members = useDepartmentMembers(department.id);
  const [editing, setEditing] = useState(false);
  const [adding, setAdding] = useState(false);

  const changePosition = useDepartmentMutation(
    (vars: { memberId: number; position: DepartmentPosition }) =>
      assignDepartment(vars.memberId, { departmentId: department.id, position: vars.position }),
    "Đã đổi chức vụ",
  );
  const remove = useDepartmentMutation(removeFromDepartment, "Đã rút khỏi ban");

  const columns: TableColumnsType<DepartmentMemberResponse> = [
    {
      title: "Họ tên",
      dataIndex: "fullName",
      // Hồ sơ hành trình của thành viên (trang của HR/BCN)
      render: (name: string, row) => <Link to={`/app/members/${row.memberId}/journey`}>{name}</Link>,
    },
    { title: "Email", dataIndex: "email", width: 240 },
    {
      title: "Chức vụ",
      dataIndex: "position",
      width: 170,
      render: (position: DepartmentPosition, row) =>
        canAssign ? (
          <Select<DepartmentPosition>
            size="small"
            style={{ width: 140 }}
            value={position}
            loading={changePosition.isPending && changePosition.variables?.memberId === row.memberId}
            onChange={(value) => changePosition.mutate({ memberId: row.memberId, position: value })}
            options={POSITIONS.map((p) => ({ value: p, label: POSITION_LABELS[p] }))}
          />
        ) : (
          POSITION_LABELS[position]
        ),
    },
    { title: "Vào ban từ", dataIndex: "startDate", width: 120, render: (date: string) => formatDate(date) },
  ];
  if (canAssign) {
    columns.push({
      title: "",
      width: 110,
      render: (_, row) => (
        <Popconfirm
          title={`Rút ${row.fullName} khỏi ${department.name}?`}
          okText="Rút khỏi ban"
          cancelText="Không"
          onConfirm={() => remove.mutate(row.memberId)}
        >
          <Button size="small" danger>
            Rút khỏi ban
          </Button>
        </Popconfirm>
      ),
    });
  }

  return (
    <>
      <Flex justify="space-between" align="center" wrap gap={12}>
        <Typography.Title level={3} style={{ margin: 0 }}>
          {department.name}
        </Typography.Title>
        <Flex gap={8}>
          {canEdit && <Button onClick={() => setEditing(true)}>Sửa thông tin</Button>}
          {canAssign && (
            <Button type="primary" icon={<UserAddOutlined />} onClick={() => setAdding(true)} disabled={!members.isSuccess}>
              Thêm thành viên
            </Button>
          )}
        </Flex>
      </Flex>
      <Typography.Paragraph type="secondary" style={{ marginTop: 8 }}>
        <Link to="/app/departments">← Các ban</Link>
      </Typography.Paragraph>
      {department.description && (
        <Typography.Paragraph style={{ whiteSpace: "pre-wrap" }}>{department.description}</Typography.Paragraph>
      )}
      {!canAssign && (
        <Typography.Paragraph type="secondary">HR gán, chuyển hoặc rút thành viên và đổi chức vụ.</Typography.Paragraph>
      )}

      {members.isError && <Alert type="error" showIcon title={errorMessage(members.error)} />}
      <Table
        rowKey="memberId"
        columns={columns}
        dataSource={members.data}
        loading={members.isPending}
        pagination={{ pageSize: 50, hideOnSinglePage: true }}
        locale={{ emptyText: "Ban chưa có thành viên" }}
        scroll={{ x: 800 }}
      />

      <DepartmentFormModal department={department} open={editing} onClose={() => setEditing(false)} />
      {members.isSuccess && (
        <AddMemberModal
          departmentId={department.id}
          departmentName={department.name}
          currentMembers={members.data}
          open={adding}
          onClose={() => setAdding(false)}
        />
      )}
    </>
  );
}
