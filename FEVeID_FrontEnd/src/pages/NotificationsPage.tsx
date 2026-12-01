import { Alert, Button, Empty, Flex, List, Segmented, Typography } from "antd";
import { useState } from "react";
import { Link } from "react-router";
import { errorMessage } from "../api/client";
import { NotificationItem } from "../notifications/NotificationItem";
import { useMarkAllRead, useMarkRead, useMyNotifications, usePosterInfo, useUnreadCount } from "../notifications/notificationQueries";
import { useOpenNotification } from "../notifications/useOpenNotification";

const PAGE_SIZE = 20;

// /app/notifications (mọi người): hộp thư thông báo (requirements 2.7). Trưởng/Phó ban và BCN có thêm nút sang trang đăng
export function NotificationsPage() {
  const [unreadOnly, setUnreadOnly] = useState(false);
  const [page, setPage] = useState(1); // antd Pagination đếm từ 1, backend đếm từ 0
  const notifications = useMyNotifications(unreadOnly, page - 1, PAGE_SIZE);
  const unreadCount = useUnreadCount();

  // Ở tab "Chưa đọc", đọc hết các dòng của trang cuối thì trang đó không còn (vd đang ở trang 3, chỉ còn 2 trang)
  // → lùi về trang cuối còn lại. Đổi state ngay trong lúc render (React cho phép khi có điều kiện dừng) thay vì
  // useEffect để khỏi vẽ một lần danh sách trống. Bỏ qua dữ liệu tạm của trang trước (isPlaceholderData)
  const totalPages = notifications.data?.totalPages ?? 0;
  if (!notifications.isPlaceholderData && totalPages > 0 && page > totalPages) {
    setPage(totalPages);
  }
  const markRead = useMarkRead();
  const markAllRead = useMarkAllRead();
  const openNotification = useOpenNotification();
  const poster = usePosterInfo();

  return (
    <Flex vertical gap={16}>
      <Flex justify="space-between" align="center" wrap gap={8}>
        <Typography.Title level={3} style={{ margin: 0 }}>
          Thông báo
        </Typography.Title>
        <Flex gap={8} wrap>
          {poster.canPost && (
            <Link to="/app/notifications/manage">
              <Button>Thông báo đã đăng</Button>
            </Link>
          )}
          <Button
            disabled={(unreadCount.data?.count ?? 0) === 0}
            loading={markAllRead.isPending}
            onClick={() => markAllRead.mutate()}
          >
            Đánh dấu tất cả đã đọc
          </Button>
        </Flex>
      </Flex>

      <Segmented
        value={unreadOnly ? "unread" : "all"}
        options={[
          { value: "all", label: "Tất cả" },
          { value: "unread", label: `Chưa đọc${unreadCount.data ? ` (${unreadCount.data.count})` : ""}` },
        ]}
        onChange={(value) => {
          setUnreadOnly(value === "unread");
          setPage(1); // đổi bộ lọc thì về trang đầu, nếu không có thể đứng ở trang không còn tồn tại
        }}
        style={{ alignSelf: "flex-start" }}
      />

      {notifications.isError && <Alert type="error" title={errorMessage(notifications.error)} />}
      <List
        // isPlaceholderData = đang hiện danh sách của trang/bộ lọc trước, chờ trang mới (khác isFetching: không nháy khi làm mới ngầm)
        loading={notifications.isPending || notifications.isPlaceholderData}
        dataSource={notifications.data?.content ?? []}
        locale={{ emptyText: <Empty description={unreadOnly ? "Không còn thông báo chưa đọc" : "Chưa có thông báo"} /> }}
        pagination={{
          current: page,
          pageSize: PAGE_SIZE,
          total: notifications.data?.totalElements ?? 0,
          showSizeChanger: false,
          hideOnSinglePage: true,
          onChange: setPage,
        }}
        renderItem={(item) => (
          <List.Item>
            <NotificationItem
              notification={item}
              onOpen={openNotification}
              onToggleRead={(n) => markRead.mutate({ id: n.id, read: !n.read })}
            />
          </List.Item>
        )}
      />
    </Flex>
  );
}
