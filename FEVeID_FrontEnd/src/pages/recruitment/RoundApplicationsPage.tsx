import { DownloadOutlined } from "@ant-design/icons";
import { Alert, App, Button, Flex, Result, Select, Spin, Table, Tag, Typography } from "antd";
import type { TableColumnsType } from "antd";
import { useState } from "react";
import { Link, useParams, useSearchParams } from "react-router";
import { errorMessage, HttpError } from "../../api/client";
import type { ApplicationStatus, ApplicationSummaryResponse, RoundResponse } from "../../api/types";
import { formatDateTime } from "../../lib/time";
import { exportApplications, type ApplicationFilters } from "../../recruitment/recruitmentApi";
import { APPLICATION_STATUSES, APPLICATION_STATUS_TAGS, roundState } from "../../recruitment/recruitmentLabels";
import { useApplications, useRecruitmentAccess, useRound } from "../../recruitment/recruitmentQueries";

// /app/recruitment/rounds/:id?departmentId=2&status=INTERVIEW: danh sách ứng viên của một đợt, lọc theo ban /
// trạng thái (requirements 4.2). Bộ lọc nằm trên URL: bấm vào một đơn rồi quay lại vẫn giữ bộ lọc
export function RoundApplicationsPage() {
  const id = Number(useParams().id);
  const round = useRound(id);

  if (round.isPending) {
    return <Spin size="large" style={{ display: "block", margin: "64px auto" }} />;
  }
  if (round.isError) {
    const notFound = round.error instanceof HttpError && round.error.status === 404;
    return (
      <Result
        status={notFound ? "404" : "error"}
        title={notFound ? "Không tìm thấy đợt tuyển" : errorMessage(round.error)}
        extra={<Link to="/app/recruitment">Về danh sách đợt tuyển</Link>}
      />
    );
  }
  return <ApplicationList round={round.data} />;
}

function ApplicationList({ round }: { round: RoundResponse }) {
  const { message } = App.useApp();
  const access = useRecruitmentAccess();
  const [searchParams, setSearchParams] = useSearchParams();
  const [exporting, setExporting] = useState(false);

  const departmentParam = searchParams.get("departmentId");
  const filters: ApplicationFilters = {
    // Trưởng/Phó ban: luôn là ban mình (backend cũng mặc định như vậy)
    departmentId: access.managedDepartment?.id ?? (departmentParam ? Number(departmentParam) : undefined),
    status: (searchParams.get("status") as ApplicationStatus | null) ?? undefined,
  };
  const applications = useApplications(round.id, filters);

  function updateParam(name: "departmentId" | "status", value: string | number | undefined) {
    const next = new URLSearchParams(searchParams);
    if (value !== undefined) next.set(name, String(value));
    else next.delete(name);
    setSearchParams(next, { replace: true });
  }

  async function handleExport() {
    setExporting(true);
    try {
      await exportApplications(round.id, filters);
    } catch (err) {
      message.error(errorMessage(err));
    } finally {
      setExporting(false);
    }
  }

  const state = roundState(round);
  const columns: TableColumnsType<ApplicationSummaryResponse> = [
    {
      title: "Họ tên",
      dataIndex: "fullName",
      render: (name: string, row) => <Link to={`/app/recruitment/applications/${row.id}`}>{name}</Link>,
    },
    { title: "Email", dataIndex: "email", width: 220 },
    { title: "SĐT", dataIndex: "phone", width: 130 },
    { title: "Trường", dataIndex: "school", width: 180 },
    { title: "Ban", dataIndex: "departmentName", width: 160 },
    {
      title: "Trạng thái",
      dataIndex: "status",
      width: 120,
      render: (status: ApplicationStatus) => (
        <Tag color={APPLICATION_STATUS_TAGS[status].color}>{APPLICATION_STATUS_TAGS[status].label}</Tag>
      ),
    },
    { title: "Nộp lúc", dataIndex: "createdAt", width: 150, render: (iso: string) => formatDateTime(iso) },
  ];

  return (
    <>
      <Flex align="center" gap={12} wrap>
        <Typography.Title level={3} style={{ margin: 0 }}>
          {round.name}
        </Typography.Title>
        <Tag color={state.color}>{state.label}</Tag>
      </Flex>
      <Typography.Paragraph type="secondary" style={{ marginTop: 8 }}>
        <Link to="/app/recruitment">← Các đợt tuyển</Link> · Nhận đơn {formatDateTime(round.opensAt)} –{" "}
        {formatDateTime(round.closesAt)}
      </Typography.Paragraph>

      <Flex gap={12} wrap justify="space-between" style={{ marginBottom: 16 }}>
        <Flex gap={12} wrap>
          {access.canManage && (
            <Select
              allowClear
              placeholder="Mọi ban"
              style={{ width: 200 }}
              value={filters.departmentId}
              onChange={(value?: number) => updateParam("departmentId", value)}
              options={round.departments.map((d) => ({ value: d.id, label: d.name }))}
            />
          )}
          <Select
            allowClear
            placeholder="Mọi trạng thái"
            style={{ width: 180 }}
            value={filters.status}
            onChange={(value?: ApplicationStatus) => updateParam("status", value)}
            options={APPLICATION_STATUSES.map((s) => ({ value: s, label: APPLICATION_STATUS_TAGS[s].label }))}
          />
        </Flex>
        <Button icon={<DownloadOutlined />} loading={exporting} onClick={handleExport}>
          Xuất CSV
        </Button>
      </Flex>

      {applications.isError && <Alert type="error" showIcon title={errorMessage(applications.error)} />}
      <Table
        rowKey="id"
        columns={columns}
        dataSource={applications.data}
        loading={applications.isPending}
        pagination={{ pageSize: 50, hideOnSinglePage: true }}
        locale={{ emptyText: "Chưa có đơn nào" }}
        scroll={{ x: 1100 }}
      />
    </>
  );
}
