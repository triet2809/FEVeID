import { PlusOutlined } from "@ant-design/icons";
import { Alert, Button, Flex, Popconfirm, Space, Spin, Table, Tag, Typography } from "antd";
import { useState } from "react";
import { Link, Navigate } from "react-router";
import { errorMessage } from "../api/client";
import type { SentNotificationResponse } from "../api/types";
import { formatDateTime } from "../lib/time";
import { NotificationFormModal } from "../notifications/NotificationFormModal";
import { CATEGORY_LABELS, describeAudience } from "../notifications/notificationLabels";
import { useDeleteNotification, usePosterInfo, useSentNotifications } from "../notifications/notificationQueries";

// /app/notifications/manage (BCN, Trưởng/Phó ban): thông báo đã đăng + đăng mới (requirements 3.2, 5.5).
// Không dùng RequireRole vì "Trưởng/Phó ban" là chức vụ trong ban chứ không phải role → trang tự kiểm tra
export function NotificationManagementPage() {
  const poster = usePosterInfo();
  const sent = useSentNotifications(poster.canPost);
  const remove = useDeleteNotification();
  // undefined = đóng; "new" = đăng mới; có dữ liệu = sửa thông báo đó
  const [editing, setEditing] = useState<SentNotificationResponse | "new" | undefined>(undefined);

  if (poster.loading) return <Spin />;
  if (!poster.canPost) return <Navigate to="/app/notifications" replace />;

  return (
    <Flex vertical gap={16}>
      <Flex justify="space-between" align="center" wrap gap={8}>
        <Typography.Title level={3} style={{ margin: 0 }}>
          Thông báo đã đăng
        </Typography.Title>
        <Space>
          <Link to="/app/notifications">
            <Button>Hộp thư</Button>
          </Link>
          <Button type="primary" icon={<PlusOutlined />} onClick={() => setEditing("new")}>
            Đăng thông báo
          </Button>
        </Space>
      </Flex>

      {sent.isError && <Alert type="error" title={errorMessage(sent.error)} />}
      <Table<SentNotificationResponse>
        rowKey="id"
        loading={sent.isPending}
        dataSource={sent.data ?? []}
        pagination={{ pageSize: 20, hideOnSinglePage: true }}
        scroll={{ x: "max-content" }}
        columns={[
          {
            title: "Thông báo",
            render: (_, n) => (
              <Flex vertical>
                <Space size={4}>
                  {n.important && <Tag color="red">Quan trọng</Tag>}
                  <Typography.Text strong>{n.title}</Typography.Text>
                </Space>
                <Typography.Text type="secondary" ellipsis style={{ maxWidth: 360 }}>
                  {n.body}
                </Typography.Text>
              </Flex>
            ),
          },
          { title: "Loại", dataIndex: "category", render: (c: SentNotificationResponse["category"]) => CATEGORY_LABELS[c] },
          { title: "Gửi tới", render: (_, n) => describeAudience(n.scope, n.departmentNames) },
          // Đã đọc / Tổng người nhận: BCN dùng để biết thông báo có tới tay mọi người chưa
          { title: "Đã đọc", align: "right", render: (_, n) => `${n.readCount}/${n.recipientCount}` },
          { title: "Đăng lúc", render: (_, n) => formatDateTime(n.createdAt) },
          { title: "Người đăng", dataIndex: "createdByName" },
          {
            title: "",
            render: (_, n) => (
              <Space>
                <Button size="small" onClick={() => setEditing(n)}>
                  Sửa
                </Button>
                <Popconfirm
                  title="Xóa thông báo này?"
                  description="Thông báo biến mất khỏi hộp thư của mọi người nhận. Không khôi phục được."
                  okText="Xóa"
                  cancelText="Hủy"
                  okButtonProps={{ danger: true }}
                  onConfirm={() => remove.mutate(n.id)}
                >
                  <Button size="small" danger>
                    Xóa
                  </Button>
                </Popconfirm>
              </Space>
            ),
          },
        ]}
      />

      <NotificationFormModal
        poster={poster}
        notification={editing === "new" ? undefined : editing}
        open={editing !== undefined}
        onClose={() => setEditing(undefined)}
      />
    </Flex>
  );
}
