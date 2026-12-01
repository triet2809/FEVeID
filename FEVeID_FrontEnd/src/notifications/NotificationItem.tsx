import { Badge, Button, Flex, Tag, Typography } from "antd";
import type { NotificationResponse } from "../api/types";
import { formatDateTime } from "../lib/time";
import { CATEGORY_COLORS, CATEGORY_LABELS, describeAudience } from "./notificationLabels";

type Props = {
  notification: NotificationResponse;
  compact?: boolean; // true = bản gọn trong popup chuông (cắt nội dung 2 dòng, không có nút đổi trạng thái)
  onOpen: (notification: NotificationResponse) => void; // bấm vào thông báo: đánh dấu đã đọc + đi tới link (nếu có)
  onToggleRead?: (notification: NotificationResponse) => void;
};

// Một dòng thông báo, dùng chung cho popup chuông và trang Thông báo.
// Chưa đọc: chấm xanh + tiêu đề đậm; đã đọc: chữ thường
export function NotificationItem({ notification, compact = false, onOpen, onToggleRead }: Props) {
  const author = notification.createdByName ?? "Hệ thống";

  return (
    <Flex
      gap={12}
      align="flex-start"
      onClick={() => onOpen(notification)}
      style={{ cursor: "pointer", width: "100%" }}
    >
      <div style={{ paddingTop: 6, width: 8, flex: "none" }}>
        <Badge status={notification.read ? "default" : "processing"} />
      </div>
      <Flex vertical gap={4} style={{ flex: 1, minWidth: 0 }}>
        <Flex gap={4} wrap align="center">
          <Tag color={CATEGORY_COLORS[notification.category]} style={{ marginInlineEnd: 0 }}>
            {CATEGORY_LABELS[notification.category]}
          </Tag>
          {notification.important && <Tag color="red" style={{ marginInlineEnd: 0 }}>Quan trọng</Tag>}
          <Typography.Text strong={!notification.read} ellipsis={compact} style={{ flex: 1, minWidth: 0 }}>
            {notification.title}
          </Typography.Text>
        </Flex>
        <Typography.Paragraph
          type="secondary"
          style={{ margin: 0, whiteSpace: "pre-wrap" }}
          ellipsis={compact ? { rows: 2 } : false}
        >
          {notification.body}
        </Typography.Paragraph>
        <Typography.Text type="secondary" style={{ fontSize: 12 }}>
          {formatDateTime(notification.createdAt)} · {author}
          {notification.scope !== "PERSONAL" && ` · ${describeAudience(notification.scope, notification.departmentNames)}`}
        </Typography.Text>
      </Flex>
      {!compact && onToggleRead && (
        <Button
          size="small"
          type="link"
          // stopPropagation: nếu không, bấm nút cũng tính là bấm vào dòng (mở link)
          onClick={(event) => {
            event.stopPropagation();
            onToggleRead(notification);
          }}
        >
          {notification.read ? "Đánh dấu chưa đọc" : "Đánh dấu đã đọc"}
        </Button>
      )}
    </Flex>
  );
}
