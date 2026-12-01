import { Card, Empty, Flex, Space, Statistic, Switch, Table, Tabs, Tag, Timeline, Typography } from "antd";
import type { TableColumnsType } from "antd";
import { useState } from "react";
import type { JourneyDepartmentStint, JourneyEvent, JourneyResponse } from "../api/types";
import { ROLE_LABELS } from "../auth/roles";
import { formatDate, formatDateTime } from "../lib/time";
import { MEMBER_STATUS_TAGS } from "../members/memberLabels";
import { POINT_TYPE_TAGS } from "../points/pointLabels";
import { describeTimelineItem, POSITION_LABELS } from "./journeyLabels";

const departmentColumns: TableColumnsType<JourneyDepartmentStint> = [
  { title: "Ban", dataIndex: "departmentName" },
  { title: "Chức vụ", dataIndex: "position", render: (_, row) => POSITION_LABELS[row.position] },
  { title: "Từ ngày", dataIndex: "startDate", render: (date: string) => formatDate(date) },
  {
    title: "Đến ngày",
    dataIndex: "endDate",
    // endDate trống = đang ở ban này
    render: (date?: string) => (date ? formatDate(date) : <Tag color="green">Hiện tại</Tag>),
  },
];

const eventColumns: TableColumnsType<JourneyEvent> = [
  { title: "Kết thúc", dataIndex: "endedAt", render: (iso: string) => formatDateTime(iso) },
  { title: "Sự kiện", dataIndex: "eventName" },
  {
    title: "Vai trò",
    dataIndex: "role",
    render: (_, row) => <Tag color={POINT_TYPE_TAGS[row.role].color}>{POINT_TYPE_TAGS[row.role].label}</Tag>,
  },
  { title: "Điểm", dataIndex: "points", align: "right", render: (points: number) => `+${points}` },
  { title: "Kỳ", dataIndex: "termName" },
];

// Personal Journey của một người (requirements 2.3). Dùng chung cho "Hành trình của tôi" và trang HR xem người khác:
// trang chỉ lo lấy dữ liệu (hook nào), phần vẽ nằm ở đây (giống một Thymeleaf fragment nhận model)
export function JourneyView({ journey }: { journey: JourneyResponse }) {
  // Backend trả cũ nhất trước; mặc định hiện mới nhất trước cho dễ xem, bật/tắt bằng công tắc
  const [newestFirst, setNewestFirst] = useState(true);
  const current = journey.departments.find((d) => !d.endDate);

  return (
    <Flex vertical gap={16}>
      <Flex gap={16} wrap>
        <Card style={{ minWidth: 180 }}>
          <Statistic title="Ngày gia nhập" value={formatDate(journey.joinedAt)} />
        </Card>
        <Card style={{ minWidth: 180 }}>
          <Statistic title="Sự kiện đã tham gia" value={journey.events.length} />
        </Card>
        <Card style={{ minWidth: 240 }}>
          <Typography.Text type="secondary">Hiện tại</Typography.Text>
          <Space wrap style={{ display: "flex", marginTop: 8 }}>
            <Tag color={MEMBER_STATUS_TAGS[journey.memberStatus].color}>
              {MEMBER_STATUS_TAGS[journey.memberStatus].label}
            </Tag>
            {journey.role !== "MEMBER" && <Tag color="purple">{ROLE_LABELS[journey.role]}</Tag>}
            {current ? (
              <Tag color="cyan">
                {current.departmentName} · {POSITION_LABELS[current.position]}
              </Tag>
            ) : (
              <Tag>Chưa thuộc ban nào</Tag>
            )}
          </Space>
        </Card>
      </Flex>

      <Tabs
        items={[
          {
            key: "timeline",
            label: "Dòng thời gian",
            children: (
              <Flex vertical gap={16}>
                <Space>
                  <Switch size="small" checked={newestFirst} onChange={setNewestFirst} />
                  <Typography.Text>Mới nhất trước</Typography.Text>
                </Space>
                <Timeline
                  mode="start"
                  reverse={newestFirst}
                  items={journey.timeline.map((item, index) => {
                    const view = describeTimelineItem(item);
                    return {
                      // Mốc không có id riêng; vị trí trong danh sách cố định (backend đã sắp xếp) nên dùng làm key được
                      key: index,
                      color: view.color,
                      icon: view.icon,
                      title: formatDate(item.date),
                      content: view.text,
                    };
                  })}
                />
              </Flex>
            ),
          },
          {
            key: "departments",
            label: `Các ban (${journey.departments.length})`,
            children: (
              <Table
                rowKey={(row) => `${row.departmentId}-${row.startDate}-${row.position}`}
                columns={departmentColumns}
                dataSource={journey.departments}
                pagination={false}
                scroll={{ x: "max-content" }}
                locale={{ emptyText: "Chưa tham gia ban nào" }}
              />
            ),
          },
          {
            key: "events",
            label: `Sự kiện (${journey.events.length})`,
            children: (
              <Table
                rowKey={(row) => `${row.eventId}`}
                columns={eventColumns}
                // Mới nhất trước cho bảng (backend trả cũ nhất trước); toReversed() không sửa mảng gốc trong cache
                dataSource={journey.events.toReversed()}
                pagination={{ pageSize: 20, hideOnSinglePage: true }}
                scroll={{ x: "max-content" }}
                locale={{ emptyText: "Chưa tham gia sự kiện nào đã chốt" }}
              />
            ),
          },
          {
            key: "awards",
            label: "Danh hiệu",
            // Danh hiệu & thành tích (requirements 7) làm ở Bài 21
            children: <Empty description="Chưa có danh hiệu" />,
          },
        ]}
      />
    </Flex>
  );
}
