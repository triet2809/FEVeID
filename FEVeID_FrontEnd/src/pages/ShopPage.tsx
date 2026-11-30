import { Alert, Card, Col, Empty, Flex, Row, Spin, Typography } from "antd";
import { errorMessage } from "../api/client";
import { MyRedemptionsTable } from "../shop/MyRedemptionsTable";
import { RewardCard } from "../shop/RewardCard";
import { redeemReward } from "../shop/shopApi";
import { useMyRedemptions, useShopMutation, useShops } from "../shop/shopQueries";

// /app/shop (mọi thành viên): các gian hàng đang mở + quà của tôi (requirements 11.3).
// Buổi tổng kết gộp nhiều kỳ thì có nhiều gian hàng, mỗi gian dùng điểm của kỳ đó
export function ShopPage() {
  const shops = useShops();
  const myRedemptions = useMyRedemptions();
  const redeem = useShopMutation(
    (rewardId: number) => redeemReward(rewardId),
    "Đổi quà thành công, nhận quà tại buổi tổng kết",
  );

  // Set ≈ HashSet bên Java: tra "kỳ này có đang mở không" cho từng dòng của bảng quà của tôi
  const openTermIds = new Set(shops.data?.map((shop) => shop.termId));

  return (
    <Flex vertical gap={24}>
      <Typography.Title level={3} style={{ margin: 0 }}>
        Đổi quà
      </Typography.Title>

      {shops.isPending && <Spin />}
      {shops.isError && <Alert type="error" title={errorMessage(shops.error)} />}
      {shops.isSuccess && shops.data.length === 0 && (
        <Empty description="Hiện chưa có gian hàng nào mở. Gian hàng thường mở vào buổi tổng kết cuối kỳ." />
      )}

      {shops.data?.map((shop) => (
        <Card
          key={shop.termId}
          title={`Gian hàng ${shop.termName}`}
          extra={
            <Typography.Text strong>
              Số dư: <Typography.Text type="success">{shop.balance} điểm</Typography.Text>
            </Typography.Text>
          }
        >
          {shop.rewards.length === 0 ? (
            <Empty description="Gian hàng chưa có quà" />
          ) : (
            // Lưới tự co giãn: điện thoại 1 cột (xs 24/24), máy tính bảng 2, laptop 3, màn hình lớn 4
            <Row gutter={[16, 16]}>
              {shop.rewards.map((item) => (
                <Col key={item.id} xs={24} sm={12} lg={8} xl={6}>
                  <RewardCard
                    item={item}
                    balance={shop.balance}
                    redeeming={redeem.isPending && redeem.variables === item.id}
                    onRedeem={() => redeem.mutate(item.id)}
                  />
                </Col>
              ))}
            </Row>
          )}
        </Card>
      ))}

      <Flex vertical gap={12}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Quà của tôi
        </Typography.Title>
        {myRedemptions.isError && <Alert type="error" title={errorMessage(myRedemptions.error)} />}
        <MyRedemptionsTable
          redemptions={myRedemptions.data}
          loading={myRedemptions.isPending}
          openTermIds={openTermIds}
        />
      </Flex>
    </Flex>
  );
}
