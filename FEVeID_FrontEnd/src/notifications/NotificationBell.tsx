import { BellOutlined } from "@ant-design/icons";
import { Alert, Badge, Button, Divider, Empty, Flex, Popover, Spin } from "antd";
import { useState } from "react";
import { useNavigate } from "react-router";
import { errorMessage } from "../api/client";
import { NotificationItem } from "./NotificationItem";
import { useMarkAllRead, useMyNotifications, useUnreadCount } from "./notificationQueries";
import { useOpenNotification } from "./useOpenNotification";

const PREVIEW_SIZE = 5;

// Chuông ở thanh trên: số chưa đọc + popup 5 thông báo mới nhất. Mở popup mới gọi API lấy 5 cái (enabled = open)
export function NotificationBell() {
  const [open, setOpen] = useState(false);
  const navigate = useNavigate();
  const unread = useUnreadCount();
  const latest = useMyNotifications(false, 0, PREVIEW_SIZE, open);
  const markAllRead = useMarkAllRead();
  const openNotification = useOpenNotification(() => setOpen(false));

  const content = (
    <div style={{ width: 360, maxWidth: "80vw" }}>
      {latest.isPending && <Spin />}
      {latest.isError && <Alert type="error" title={errorMessage(latest.error)} />}
      {latest.isSuccess && latest.data.content.length === 0 && (
        <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Chưa có thông báo" />
      )}
      {latest.isSuccess && (
        <Flex vertical>
          {latest.data.content.map((item, index) => (
            <div key={item.id}>
              {index > 0 && <Divider style={{ margin: "8px 0" }} />}
              <NotificationItem notification={item} compact onOpen={openNotification} />
            </div>
          ))}
        </Flex>
      )}
      <Divider style={{ margin: "8px 0" }} />
      <Flex justify="space-between">
        <Button
          type="link"
          size="small"
          disabled={(unread.data?.count ?? 0) === 0}
          loading={markAllRead.isPending}
          onClick={() => markAllRead.mutate()}
        >
          Đánh dấu tất cả đã đọc
        </Button>
        <Button
          type="link"
          size="small"
          onClick={() => {
            setOpen(false);
            navigate("/app/notifications");
          }}
        >
          Xem tất cả
        </Button>
      </Flex>
    </div>
  );

  return (
    <Popover content={content} trigger="click" placement="bottomRight" open={open} onOpenChange={setOpen} arrow={false}>
      <Badge count={unread.data?.count ?? 0} overflowCount={99} size="small">
        <Button type="text" shape="circle" aria-label="Thông báo" icon={<BellOutlined style={{ fontSize: 18 }} />} />
      </Badge>
    </Popover>
  );
}
