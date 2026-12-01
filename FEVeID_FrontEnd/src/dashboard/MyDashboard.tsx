import { Card, Col, Flex, Row, Statistic, Timeline, Typography } from "antd";
import { Link } from "react-router";
import type { MyDashboardResponse } from "../api/types";
import { describeTimelineItem, POSITION_LABELS } from "../journey/journeyLabels";
import { formatDate } from "../lib/time";
import { DashboardEventList } from "./DashboardEventList";

// Dashboard của mọi thành viên (requirements 10 – Member). Danh hiệu thêm ở Bài 21
export function MyDashboard({ data }: { data: MyDashboardResponse }) {
  return (
    <Flex vertical gap={16}>
      <Typography.Text type="secondary">
        {data.department
          ? `Ban ${data.department.departmentName} · ${POSITION_LABELS[data.department.position]}`
          : "Bạn chưa thuộc ban nào"}
      </Typography.Text>

      <Row gutter={[16, 16]}>
        <Col xs={24} sm={12} lg={8}>
          <Card>
            <Statistic title="Sự kiện đã tham gia" value={data.eventsJoined} />
            <Typography.Text type="secondary">
              Tổ chức {data.organized} · Hỗ trợ {data.supported} · Tham gia {data.attended}
            </Typography.Text>
          </Card>
        </Col>
        <Col xs={24} sm={12} lg={8}>
          <Card>
            {/* Không có kỳ hiện tại (khoảng trống giữa 2 kỳ) thì nói rõ thay vì hiện 0 */}
            <Statistic
              title={data.currentTermName ? `Điểm kỳ ${data.currentTermName}` : "Hiện không trong kỳ hoạt động"}
              value={data.currentTermName ? data.termPoints : "—"}
              suffix={data.currentTermName ? "điểm" : undefined}
            />
            <Link to="/app/points">Xem lịch sử điểm</Link>
          </Card>
        </Col>
        <Col xs={24} sm={12} lg={8}>
          <Card>
            <Statistic title="Tổng điểm trọn đời" value={data.lifetimePoints} suffix="điểm" />
          </Card>
        </Col>
      </Row>

      <Row gutter={[16, 16]}>
        <Col xs={24} lg={12}>
          <Card title="Sự kiện sắp tới của tôi" extra={<Link to="/app/my-events">Tất cả</Link>}>
            <DashboardEventList
              events={data.upcomingEvents}
              emptyText="Bạn chưa đăng ký sự kiện sắp tới nào"
              linkTo={(event) => `/events/${event.id}`}
            />
          </Card>
        </Col>
        <Col xs={24} lg={12}>
          <Card title="Hoạt động gần đây" extra={<Link to="/app/journey">Xem hành trình</Link>}>
            <Timeline
              mode="start"
              items={data.recentActivities.map((item, index) => {
                const view = describeTimelineItem(item);
                return {
                  // backend đã sắp xếp (mới nhất trước) → vị trí cố định, dùng làm key được
                  key: index,
                  color: view.color,
                  icon: view.icon,
                  title: formatDate(item.date),
                  content: view.text,
                };
              })}
            />
          </Card>
        </Col>
      </Row>
    </Flex>
  );
}
