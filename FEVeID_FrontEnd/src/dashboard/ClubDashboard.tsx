import { Alert, Card, Col, Empty, Flex, Progress, Row, Statistic, Tag, Typography, theme } from "antd";
import { Link } from "react-router";
import type { ClubDashboardResponse } from "../api/types";
import { ROLE_GROUPS } from "../auth/roles";
import { useCurrentUser } from "../auth/useMe";
import { DashboardEventList } from "./DashboardEventList";
import { MemberStatusStats } from "./MemberStatusStats";

// Top 3 có màu huy chương như trang Bảng xếp hạng
const MEDALS: Record<number, string> = { 1: "gold", 2: "default", 3: "orange" };

// Dashboard toàn CLB cho HR/BCN (requirements 10). Tuyển CTV, Ticket thêm khi có module đó
export function ClubDashboard({ data }: { data: ClubDashboardResponse }) {
  // Thanh dài nhất = ban đông nhất (không chia cho tổng: ban nhỏ vẫn nhìn thấy được)
  const largest = Math.max(1, ...data.byDepartment.map((d) => d.memberCount), data.withoutDepartment);
  // Chỉ BCN duyệt đề xuất (HR không xem được đề xuất) → chỉ nhắc BCN
  const canReview = ROLE_GROUPS.proposalReviewers.includes(useCurrentUser().role);

  return (
    <Flex vertical gap={16}>
      {canReview && data.pendingProposals > 0 && (
        <Alert
          type="warning"
          showIcon
          title={`Có ${data.pendingProposals} đề xuất sự kiện chờ duyệt`}
          action={<Link to="/app/proposals/review">Xem</Link>}
        />
      )}
      <Row gutter={[16, 16]}>
        <Col xs={12} lg={6}>
          <Card>
            <Statistic title="Tổng thành viên" value={data.totalMembers} />
          </Card>
        </Col>
        <Col xs={12} lg={6}>
          <Card>
            <Statistic title="Số ban" value={data.totalDepartments} />
          </Card>
        </Col>
        <Col xs={12} lg={6}>
          <Card>
            <Statistic title="Sự kiện đã công bố" value={data.publishedEvents} />
          </Card>
        </Col>
        <Col xs={12} lg={6}>
          <Card>
            <Statistic title="Đang diễn ra" value={data.ongoingEvents.length} suffix="sự kiện" />
          </Card>
        </Col>
      </Row>

      <MemberStatusStats counts={data.byStatus} />

      <Row gutter={[16, 16]}>
        <Col xs={24} lg={12}>
          <Card title="Thành viên theo ban" extra={<Link to="/app/members">Danh sách</Link>}>
            <Flex vertical gap={8}>
              {data.byDepartment.map((d) => (
                <DepartmentBar key={d.departmentId} name={d.departmentName} count={d.memberCount} max={largest} />
              ))}
              <DepartmentBar name="Chưa có ban" count={data.withoutDepartment} max={largest} muted />
            </Flex>
          </Card>
        </Col>
        <Col xs={24} lg={12}>
          <Card
            title={data.currentTermName ? `Hoạt động nhiều nhất kỳ ${data.currentTermName}` : "Hoạt động nhiều nhất"}
            extra={<Link to="/app/leaderboard">Bảng xếp hạng</Link>}
          >
            {data.topMembers.length === 0 ? (
              <Empty
                image={Empty.PRESENTED_IMAGE_SIMPLE}
                description={data.currentTermName ? "Kỳ này chưa ai có điểm" : "Hiện không trong kỳ hoạt động"}
              />
            ) : (
              <Flex vertical gap={8}>
                {data.topMembers.map((m) => (
                  <Flex key={m.memberId} justify="space-between" align="center">
                    <span>
                      {MEDALS[m.rank] ? <Tag color={MEDALS[m.rank]}>#{m.rank}</Tag> : `#${m.rank} `}
                      <Link to={`/app/member-points?member=${m.memberId}`}>{m.fullName}</Link>
                    </span>
                    <Typography.Text strong>{m.points} điểm</Typography.Text>
                  </Flex>
                ))}
              </Flex>
            )}
          </Card>
        </Col>
      </Row>

      <Row gutter={[16, 16]}>
        <Col xs={24} lg={12}>
          <Card title="Đang diễn ra">
            <DashboardEventList
              events={data.ongoingEvents}
              emptyText="Không có sự kiện nào đang diễn ra"
              linkTo={(event) => `/app/events/${event.id}`}
            />
          </Card>
        </Col>
        <Col xs={24} lg={12}>
          <Card title="Sắp diễn ra" extra={<Link to="/app/events">Quản lý sự kiện</Link>}>
            <DashboardEventList
              events={data.upcomingEvents}
              emptyText="Chưa có sự kiện sắp tới"
              linkTo={(event) => `/app/events/${event.id}`}
            />
          </Card>
        </Col>
      </Row>
    </Flex>
  );
}

function DepartmentBar({ name, count, max, muted }: { name: string; count: number; max: number; muted?: boolean }) {
  // Màu lấy từ theme (ConfigProvider) thay vì viết cứng mã màu
  const { token } = theme.useToken();
  return (
    <div>
      <Flex justify="space-between">
        <Typography.Text type={muted ? "secondary" : undefined}>{name}</Typography.Text>
        <Typography.Text>{count}</Typography.Text>
      </Flex>
      <Progress percent={(count / max) * 100} showInfo={false} status="normal" strokeColor={muted ? token.colorTextQuaternary : undefined} />
    </div>
  );
}
