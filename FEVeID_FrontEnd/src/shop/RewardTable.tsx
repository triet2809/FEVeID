import { EditOutlined, EyeInvisibleOutlined, EyeOutlined, GiftOutlined, UploadOutlined } from "@ant-design/icons";
import { App, Button, Flex, Image, Space, Table, Tag, Typography, Upload } from "antd";
import type { TableColumnsType } from "antd";
import type { RewardResponse } from "../api/types";
import { changeRewardVisibility, uploadRewardImage } from "./shopApi";
import { useShopMutation } from "./shopQueries";
import { rewardThumb } from "./shopLabels";

const MAX_BYTES = 10 * 1024 * 1024; // = ImageValidator.MAX_BYTES bên backend
const ACCEPT = "image/jpeg,image/png,image/webp";

type Props = {
  rewards: RewardResponse[] | undefined;
  loading: boolean;
  onEdit: (reward: RewardResponse) => void;
};

// Bảng quà của một kỳ cho HR/BCN: có cả món ẩn, số đã đổi, số còn lại
export function RewardTable({ rewards, loading, onEdit }: Props) {
  const { message } = App.useApp();
  const toggle = useShopMutation(
    (reward: RewardResponse) => changeRewardVisibility(reward.id, !reward.hidden),
    "Đã cập nhật hiển thị",
  );
  const upload = useShopMutation(
    ({ id, file }: { id: number; file: File }) => uploadRewardImage(id, file),
    "Đã cập nhật ảnh",
  );

  // Kiểm tra sớm cho đỡ chờ (giống BannerSection); backend vẫn tự kiểm tra magic bytes
  function handleSelect(id: number, file: File): false {
    if (!ACCEPT.split(",").includes(file.type)) {
      message.error("Chỉ nhận ảnh JPG, PNG hoặc WebP");
    } else if (file.size > MAX_BYTES) {
      message.error("Ảnh tối đa 10MB");
    } else {
      upload.mutate({ id, file });
    }
    return false; // antd KHÔNG tự gửi; mình gửi qua api.upload để có cookie + CSRF
  }

  const columns: TableColumnsType<RewardResponse> = [
    {
      title: "Ảnh",
      key: "image",
      render: (_, r) =>
        r.imageUrl ? (
          <Image
            src={rewardThumb(r.imageUrl, 96)}
            preview={{ src: rewardThumb(r.imageUrl, 800) }}
            width={48}
            height={48}
            style={{ objectFit: "cover", borderRadius: 4 }}
            alt={r.name}
          />
        ) : (
          <GiftOutlined style={{ fontSize: 24, color: "#bfbfbf" }} />
        ),
    },
    {
      title: "Tên quà",
      dataIndex: "name",
      render: (_, r) => (
        <Space>
          <Typography.Text delete={r.hidden}>{r.name}</Typography.Text>
          {r.hidden && <Tag>Đang ẩn</Tag>}
        </Space>
      ),
    },
    { title: "Điểm", dataIndex: "pointCost", align: "right" },
    { title: "Số lượng", dataIndex: "quantity", align: "right" },
    { title: "Đã đổi", dataIndex: "redeemedCount", align: "right" },
    {
      title: "Còn lại",
      dataIndex: "remaining",
      align: "right",
      render: (remaining: number) => (
        <Typography.Text type={remaining === 0 ? "danger" : undefined}>{remaining}</Typography.Text>
      ),
    },
    {
      title: "Mỗi người",
      dataIndex: "limitPerMember",
      align: "right",
      render: (limit?: number) => limit ?? "Không giới hạn",
    },
    {
      title: "Thao tác",
      key: "actions",
      render: (_, r) => (
        <Flex gap={4} wrap>
          <Button size="small" icon={<EditOutlined />} onClick={() => onEdit(r)}>
            Sửa
          </Button>
          <Upload accept={ACCEPT} showUploadList={false} beforeUpload={(file) => handleSelect(r.id, file)}>
            <Button
              size="small"
              icon={<UploadOutlined />}
              loading={upload.isPending && upload.variables?.id === r.id}
            >
              {r.imageUrl ? "Đổi ảnh" : "Ảnh"}
            </Button>
          </Upload>
          {/* Ẩn thay vì xóa: lượt đã đổi vẫn giữ nguyên, HR vẫn trao bình thường */}
          <Button
            size="small"
            icon={r.hidden ? <EyeOutlined /> : <EyeInvisibleOutlined />}
            loading={toggle.isPending && toggle.variables?.id === r.id}
            onClick={() => toggle.mutate(r)}
          >
            {r.hidden ? "Hiện" : "Ẩn"}
          </Button>
        </Flex>
      ),
    },
  ];

  return (
    <Table
      rowKey="id"
      columns={columns}
      dataSource={rewards}
      loading={loading}
      pagination={false}
      scroll={{ x: "max-content" }}
      locale={{ emptyText: "Kỳ này chưa có phần quà nào" }}
    />
  );
}
