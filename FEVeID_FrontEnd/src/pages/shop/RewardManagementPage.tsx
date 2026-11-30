import { PlusOutlined } from "@ant-design/icons";
import { Alert, App, Button, Flex, Select, Switch, Tabs, Typography } from "antd";
import { useState } from "react";
import { useSearchParams } from "react-router";
import { errorMessage } from "../../api/client";
import type { RewardResponse } from "../../api/types";
import { RewardFormModal } from "../../shop/RewardFormModal";
import { RewardTable } from "../../shop/RewardTable";
import { useRewards } from "../../shop/shopQueries";
import { TermRedemptionTable } from "../../shop/TermRedemptionTable";
import { useChangeShopStatus, useTerms } from "../../terms/termQueries";

// Modal đang mở: đóng / thêm mới / sửa một món
type Editing = { mode: "closed" } | { mode: "create" } | { mode: "edit"; reward: RewardResponse };

// /app/shop-admin?term=3 (HR/BCN): chọn kỳ → mở/đóng gian hàng, quản lý quà, danh sách nhận quà.
// Kỳ đang chọn nằm trên URL (giống MemberPointsPage) nên tải lại trang vẫn đúng kỳ
export function RewardManagementPage() {
  const { modal } = App.useApp();
  const [params, setParams] = useSearchParams();
  const terms = useTerms();
  const changeShop = useChangeShopStatus();
  const [editing, setEditing] = useState<Editing>({ mode: "closed" });

  // Chưa chọn trên URL → mặc định kỳ đang mở gian hàng, không có thì kỳ mới nhất (danh sách đã xếp mới nhất trước)
  const fromUrl = params.get("term") ? Number(params.get("term")) : undefined;
  const term =
    terms.data?.find((t) => t.id === fromUrl) ??
    terms.data?.find((t) => t.shopOpen) ??
    terms.data?.[0];
  const rewards = useRewards(term?.id);

  const toggleShop = (open: boolean) => {
    if (!term) return;
    modal.confirm({
      title: open ? `Mở gian hàng ${term.name}?` : `Đóng gian hàng ${term.name}?`,
      content: open
        ? "Thành viên thấy các món không ẩn và đổi được bằng điểm của kỳ này."
        : "Thành viên không đổi và không tự hủy được nữa (HR/BCN vẫn trao và hủy giúp được). Nên xuất CSV để chuẩn bị quà.",
      okText: open ? "Mở gian hàng" : "Đóng gian hàng",
      cancelText: "Không",
      onOk: () => changeShop.mutate({ termId: term.id, open }),
    });
  };

  return (
    <Flex vertical gap={16}>
      <Typography.Title level={3} style={{ margin: 0 }}>
        Quản lý shop đổi quà
      </Typography.Title>

      {terms.isError && <Alert type="error" title={errorMessage(terms.error)} />}
      {terms.isSuccess && terms.data.length === 0 && (
        <Alert type="info" title="Chưa có kỳ nào. Kỳ được tạo tự động khi phát điểm, hoặc HR/BCN tạo ở trang Kỳ học." />
      )}

      <Flex gap={16} wrap align="center">
        <Select
          style={{ minWidth: 200 }}
          loading={terms.isPending}
          value={term?.id}
          options={terms.data?.map((t) => ({
            value: t.id,
            label: t.shopOpen ? `${t.name} (đang mở)` : t.name,
          }))}
          onChange={(id: number) => setParams({ term: String(id) })}
        />
        {term && (
          <Flex gap={8} align="center">
            {/* checked lấy từ server (term.shopOpen), không giữ state riêng: bấm → hỏi lại → gọi API → tải lại danh sách kỳ */}
            <Switch checked={term.shopOpen} loading={changeShop.isPending} onChange={toggleShop} />
            <Typography.Text>{term.shopOpen ? "Gian hàng đang mở" : "Gian hàng đang đóng"}</Typography.Text>
          </Flex>
        )}
      </Flex>

      {term && (
        <Tabs
          items={[
            {
              key: "rewards",
              label: "Phần quà",
              children: (
                <Flex vertical gap={12}>
                  <Flex justify="flex-end">
                    <Button type="primary" icon={<PlusOutlined />} onClick={() => setEditing({ mode: "create" })}>
                      Thêm quà
                    </Button>
                  </Flex>
                  {rewards.isError && <Alert type="error" title={errorMessage(rewards.error)} />}
                  <RewardTable
                    rewards={rewards.data}
                    loading={rewards.isPending}
                    onEdit={(reward) => setEditing({ mode: "edit", reward })}
                  />
                </Flex>
              ),
            },
            {
              key: "redemptions",
              label: "Đăng ký nhận quà",
              // key={term.id}: đổi kỳ thì vẽ lại bảng từ đầu (bộ lọc quay về "Chờ nhận")
              children: <TermRedemptionTable key={term.id} termId={term.id} />,
            },
          ]}
        />
      )}

      {term && (
        <RewardFormModal
          termId={term.id}
          reward={editing.mode === "edit" ? editing.reward : undefined}
          open={editing.mode !== "closed"}
          onClose={() => setEditing({ mode: "closed" })}
        />
      )}
    </Flex>
  );
}
