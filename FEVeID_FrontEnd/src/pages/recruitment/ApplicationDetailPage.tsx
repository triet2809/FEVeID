import { Button, Card, Descriptions, Flex, Form, Input, Result, Select, Spin, Tag, Typography } from "antd";
import { Link, useParams } from "react-router";
import { errorMessage, HttpError } from "../../api/client";
import type { ApplicationResponse, ApplicationStatusRequest } from "../../api/types";
import { formatDateTime } from "../../lib/time";
import { changeApplicationStatus } from "../../recruitment/recruitmentApi";
import { allowedNextStatuses, APPLICATION_STATUS_TAGS } from "../../recruitment/recruitmentLabels";
import { useApplication, useRecruitmentMutation } from "../../recruitment/recruitmentQueries";

// /app/recruitment/applications/:id: hồ sơ ứng viên. HR/BCN đổi trạng thái + ghi chú; Trưởng/Phó ban chỉ xem.
// Đơn vào ban khác → backend trả 404
export function ApplicationDetailPage() {
  const id = Number(useParams().id);
  const application = useApplication(id);

  if (application.isPending) {
    return <Spin size="large" style={{ display: "block", margin: "64px auto" }} />;
  }
  if (application.isError) {
    const notFound = application.error instanceof HttpError && application.error.status === 404;
    return (
      <Result
        status={notFound ? "404" : "error"}
        title={notFound ? "Không tìm thấy đơn ứng tuyển" : errorMessage(application.error)}
        extra={<Link to="/app/recruitment">Về Tuyển CTV</Link>}
      />
    );
  }
  return <ApplicationDetail application={application.data} />;
}

function ApplicationDetail({ application }: { application: ApplicationResponse }) {
  const tag = APPLICATION_STATUS_TAGS[application.status];
  return (
    <>
      <Flex align="center" gap={12} wrap>
        <Typography.Title level={3} style={{ margin: 0 }}>
          {application.fullName}
        </Typography.Title>
        <Tag color={tag.color}>{tag.label}</Tag>
      </Flex>
      <Typography.Paragraph type="secondary" style={{ marginTop: 8 }}>
        <Link to={`/app/recruitment/rounds/${application.roundId}`}>← {application.roundName}</Link>
      </Typography.Paragraph>

      <Flex vertical gap={16}>
        {application.manageable && <StatusForm application={application} />}
        <Descriptions column={1} bordered size="small" styles={{ label: { width: 180 } }}>
          <Descriptions.Item label="Ban mong muốn">{application.departmentName}</Descriptions.Item>
          <Descriptions.Item label="Email">
            <a href={`mailto:${application.email}`}>{application.email}</a>
          </Descriptions.Item>
          <Descriptions.Item label="Số điện thoại">{application.phone}</Descriptions.Item>
          <Descriptions.Item label="MSSV">{application.studentCode ?? "—"}</Descriptions.Item>
          <Descriptions.Item label="Trường">{application.school}</Descriptions.Item>
          <Descriptions.Item label="Ngành · Khóa">
            {application.major} · {application.cohort}
          </Descriptions.Item>
          <Descriptions.Item label="Giới thiệu">
            <Typography.Paragraph style={{ whiteSpace: "pre-wrap", margin: 0 }}>
              {application.introduction}
            </Typography.Paragraph>
          </Descriptions.Item>
          <Descriptions.Item label="CV / Portfolio">
            {application.cvUrl ? (
              // noopener noreferrer: link do khách nhập, không cho trang lạ điều khiển tab của mình
              <a href={application.cvUrl} target="_blank" rel="noopener noreferrer">
                {application.cvUrl}
              </a>
            ) : (
              "—"
            )}
          </Descriptions.Item>
          {!application.manageable && (
            <Descriptions.Item label="Ghi chú của HR">{application.note ?? "—"}</Descriptions.Item>
          )}
          <Descriptions.Item label="Nộp lúc">{formatDateTime(application.createdAt)}</Descriptions.Item>
          <Descriptions.Item label="Cập nhật">{formatDateTime(application.updatedAt)}</Descriptions.Item>
        </Descriptions>
      </Flex>
    </>
  );
}

// HR/BCN: chọn trạng thái mới (chỉ các bước đi tiếp được) + ghi chú nội bộ. Ghi chú gửi lên GHI ĐÈ bản cũ,
// nên form điền sẵn ghi chú hiện tại
function StatusForm({ application }: { application: ApplicationResponse }) {
  const change = useRecruitmentMutation(
    (request: ApplicationStatusRequest) => changeApplicationStatus(application.id, request),
    "Đã cập nhật đơn ứng tuyển",
  );
  const options = allowedNextStatuses(application.status).map((s) => ({
    value: s,
    label: APPLICATION_STATUS_TAGS[s].label,
  }));

  return (
    <Card title="Xử lý đơn" size="small">
      <Form<ApplicationStatusRequest>
        // key: dữ liệu mới về (sau khi lưu) thì vẽ lại form với giá trị mới
        key={application.updatedAt}
        layout="vertical"
        initialValues={{ status: application.status, note: application.note }}
        onFinish={(values) => change.mutate(values)}
      >
        <Form.Item label="Trạng thái" name="status" style={{ maxWidth: 240 }}>
          <Select options={options} />
        </Form.Item>
        <Form.Item
          label="Ghi chú nội bộ (ứng viên không thấy)"
          name="note"
          rules={[{ max: 2000, message: "Tối đa 2000 ký tự" }]}
        >
          <Input.TextArea autoSize={{ minRows: 2, maxRows: 6 }} showCount maxLength={2000} />
        </Form.Item>
        <Button type="primary" htmlType="submit" loading={change.isPending}>
          Lưu
        </Button>
      </Form>
    </Card>
  );
}
