import { Card, Col, Empty, Flex, Row, Statistic, Tag, Typography } from "antd";
import type { DepartmentDashboardResponse } from "../api/types";
import { formatDateTime } from "../lib/time";
import { POINT_TYPE_TAGS } from "../points/pointLabels";
import { MemberStatusStats } from "./MemberStatusStats";

// Dashboard của Trưởng/Phó ban cho ban mình (requirements 10 – Ban Điều Hành)
export function DepartmentDashboard({ data }: { data: DepartmentDashboardResponse }) {
  return (
    <Flex vertical gap={16}>
      <Row gutter={[16, 16]}>
        <Col xs={24} sm={12}>
          <Card>
            <Statistic title={`Thành viên ban ${data.departmentName}`} value={data.totalMembers} />
          </Card>
        </Col>
        <Col xs={24} sm={12}>
          <Card>
            <Statistic
              title={
                data.currentTermName
                  ? `Đã tham gia sự kiện trong kỳ ${data.currentTermName}`
                  : "Hiện không trong kỳ hoạt động"
              }
              value={data.currentTermName ? data.membersInEvents : "—"}
              suffix={data.currentTermName ? `/ ${data.totalMembers} người` : undefined}
            />
          </Card>
        </Col>
      </Row>

      <MemberStatusStats counts={data.byStatus} />

      <Card title="Hoạt động gần đây của ban">
        {data.recentActivities.length === 0 ? (
          <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Ban chưa có ai tham gia sự kiện đã chốt" />
        ) : (
          <Flex vertical gap={10}>
            {data.recentActivities.map((a) => (
              // Một người chỉ có 1 dòng điểm cho mỗi sự kiện (unique index V12) → ghép 2 id làm key
              <Flex key={`${a.memberId}-${a.eventId}`} gap={8} align="center" wrap>
                <Typography.Text strong>{a.memberName}</Typography.Text>
                <Tag color={POINT_TYPE_TAGS[a.role].color}>{POINT_TYPE_TAGS[a.role].label}</Tag>
                <Typography.Text>{a.eventName}</Typography.Text>
                <Tag color="green">+{a.points} điểm</Tag>
                <Typography.Text type="secondary">{formatDateTime(a.recordedAt)}</Typography.Text>
              </Flex>
            ))}
          </Flex>
        )}
      </Card>
    </Flex>
  );
}
