import { Empty, Flex, Tag, Typography } from "antd";
import { Link } from "react-router";
import type { DashboardEvent } from "../api/types";
import { STATUS_TAGS } from "../events/eventLabels";
import { formatDateTime } from "../lib/time";

// Danh sách sự kiện gọn cho dashboard: tên, trạng thái, giờ, địa điểm.
// linkTo: mỗi dashboard dẫn tới trang khác (member → trang công khai, HR/BCN → trang quản lý)
export function DashboardEventList({
  events,
  emptyText,
  linkTo,
}: {
  events: DashboardEvent[];
  emptyText: string;
  linkTo: (event: DashboardEvent) => string;
}) {
  if (events.length === 0) {
    return <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={emptyText} />;
  }
  return (
    <Flex vertical gap={12}>
      {events.map((event) => (
        <Flex key={event.id} vertical gap={2}>
          <Flex gap={8} align="center" wrap>
            <Link to={linkTo(event)}>
              <Typography.Text strong>{event.name}</Typography.Text>
            </Link>
            <Tag color={STATUS_TAGS[event.status].color}>{event.phaseName}</Tag>
          </Flex>
          <Typography.Text type="secondary">
            {formatDateTime(event.startsAt)} – {formatDateTime(event.endsAt)}
            {event.location ? ` · ${event.location}` : ""}
          </Typography.Text>
        </Flex>
      ))}
    </Flex>
  );
}
