import { GiftOutlined } from "@ant-design/icons";
import { Button, Card, Flex, Popconfirm, Tag, Tooltip, Typography } from "antd";
import type { ShopRewardItem } from "../api/types";
import { rewardThumb } from "./shopLabels";

type Props = {
  item: ShopRewardItem;
  balance: number; // số dư của kỳ chứa món này
  redeeming: boolean;
  onRedeem: () => void;
};

// Lý do không đổi được, kiểm tra ở trình duyệt để nút bấm xám sẵn cho dễ hiểu.
// Chỉ để HIỂN THỊ: số liệu có thể cũ (người khác vừa đổi món cuối) → backend vẫn kiểm tra lại
// khi đã khóa dòng (Bài 15.3) và trả 409 nếu không hợp lệ
function blockedReason(item: ShopRewardItem, balance: number): string | undefined {
  if (item.remaining <= 0) return "Phần quà đã hết";
  if (item.limitPerMember != null && item.myCount >= item.limitPerMember)
    return `Bạn đã đổi tối đa ${item.limitPerMember} lượt`;
  if (balance < item.pointCost) return `Thiếu ${item.pointCost - balance} điểm`;
  return undefined;
}

// Một món quà trong gian hàng (giống một ô sản phẩm ở trang mua sắm)
export function RewardCard({ item, balance, redeeming, onRedeem }: Props) {
  const blocked = blockedReason(item, balance);

  return (
    <Card
      cover={
        item.imageUrl ? (
          <img
            src={rewardThumb(item.imageUrl, 480)}
            alt={item.name}
            style={{ aspectRatio: "4 / 3", objectFit: "cover" }}
          />
        ) : (
          // Bọc <div>: antd ép con trực tiếp của cover thành display:block → Flex mất căn giữa
          <div>
            <Flex
              align="center"
              justify="center"
              style={{ aspectRatio: "4 / 3", background: "#f5f5f5", fontSize: 48, color: "#bfbfbf" }}
            >
              <GiftOutlined />
            </Flex>
          </div>
        )
      }
    >
      <Flex vertical gap={8}>
        <Typography.Title level={5} style={{ margin: 0 }}>
          {item.name}
        </Typography.Title>
        {item.description && (
          // ellipsis rows 3: mô tả dài thì cắt bớt, bấm "Xem thêm" để mở
          <Typography.Paragraph type="secondary" ellipsis={{ rows: 3, expandable: true }} style={{ margin: 0 }}>
            {item.description}
          </Typography.Paragraph>
        )}
        <Flex gap={4} wrap>
          <Tag color="magenta">{item.pointCost} điểm</Tag>
          <Tag color={item.remaining > 0 ? "blue" : "default"}>Còn {item.remaining}</Tag>
          {item.limitPerMember != null && (
            <Tag>
              Đã đổi {item.myCount}/{item.limitPerMember}
            </Tag>
          )}
          {item.limitPerMember == null && item.myCount > 0 && <Tag>Đã đổi {item.myCount}</Tag>}
        </Flex>

        {blocked ? (
          // Nút bị khóa không nhận chuột → bọc trong <span> để Tooltip vẫn hiện lý do
          <Tooltip title={blocked}>
            <span>
              <Button block disabled>
                Đổi quà
              </Button>
            </span>
          </Tooltip>
        ) : (
          <Popconfirm
            title={`Đổi "${item.name}"?`}
            description={`Trừ ${item.pointCost} điểm, số dư còn ${balance - item.pointCost}. Hủy được khi gian hàng còn mở.`}
            okText="Đổi"
            cancelText="Không"
            onConfirm={onRedeem}
          >
            <Button type="primary" block loading={redeeming}>
              Đổi quà
            </Button>
          </Popconfirm>
        )}
      </Flex>
    </Card>
  );
}
