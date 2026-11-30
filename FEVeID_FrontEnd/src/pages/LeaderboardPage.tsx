import { Alert, Flex, Segmented, Select, Table, Tag, Typography } from "antd";
import type { TableColumnsType } from "antd";
import dayjs from "dayjs";
import { Link, useSearchParams } from "react-router";
import { errorMessage } from "../api/client";
import type { LeaderboardEntryResponse } from "../api/types";
import { CLUB_TZ } from "../lib/time";
import { useLeaderboard } from "../points/pointQueries";
import { useTerms } from "../terms/termQueries";

// Top 3 có màu huy chương; còn lại số thường
const MEDALS: Record<number, string> = { 1: "gold", 2: "default", 3: "orange" };

const columns: TableColumnsType<LeaderboardEntryResponse> = [
  {
    title: "Hạng",
    dataIndex: "rank",
    width: 80,
    render: (rank: number) => (MEDALS[rank] ? <Tag color={MEDALS[rank]}>#{rank}</Tag> : `#${rank}`),
  },
  {
    title: "Họ tên",
    dataIndex: "fullName",
    // Link ≈ thẻ <a> nhưng không tải lại cả trang: bấm tên → xem lịch sử điểm của người đó
    render: (_, row) => <Link to={`/app/member-points?member=${row.memberId}`}>{row.fullName}</Link>,
  },
  { title: "MSSV", dataIndex: "studentCode", render: (code?: string) => code ?? "—" },
  {
    title: "Điểm",
    dataIndex: "points",
    align: "right",
    render: (points: number) => <Typography.Text strong>{points}</Typography.Text>,
  },
];

// /app/leaderboard?term=3 hoặc ?scope=lifetime (HR/BCN, requirements 11.4).
// Điểm kiếm được: đổi quà không làm tụt hạng; cùng điểm cùng hạng (10, 10, 8 → 1, 1, 3)
export function LeaderboardPage() {
  const [params, setParams] = useSearchParams();
  const terms = useTerms();
  const lifetime = params.get("scope") === "lifetime";

  // Chưa chọn kỳ → kỳ chứa hôm nay (giờ VN), không có thì kỳ mới nhất.
  // So sánh chuỗi "YYYY-MM-DD" đúng thứ tự thời gian nên không cần đổi sang Date
  const today = dayjs().tz(CLUB_TZ).format("YYYY-MM-DD");
  const fromUrl = params.get("term") ? Number(params.get("term")) : undefined;
  const term =
    terms.data?.find((t) => t.id === fromUrl) ??
    terms.data?.find((t) => t.startDate <= today && today <= t.endDate) ??
    terms.data?.[0];

  // Theo kỳ mà danh sách kỳ chưa tải xong → chưa biết termId, đừng gọi nhầm sang "trọn đời"
  const ready = lifetime || term !== undefined;
  const leaderboard = useLeaderboard(lifetime ? undefined : term?.id, ready);

  return (
    <Flex vertical gap={16}>
      <Typography.Title level={3} style={{ margin: 0 }}>
        Bảng xếp hạng điểm
      </Typography.Title>

      <Flex gap={12} wrap align="center">
        <Segmented
          value={lifetime ? "lifetime" : "term"}
          options={[
            { value: "term", label: "Theo kỳ" },
            { value: "lifetime", label: "Trọn đời" },
          ]}
          onChange={(value) => setParams(value === "lifetime" ? { scope: "lifetime" } : {})}
        />
        {!lifetime && (
          <Select
            style={{ minWidth: 180 }}
            loading={terms.isPending}
            value={term?.id}
            options={terms.data?.map((t) => ({ value: t.id, label: t.name }))}
            onChange={(id: number) => setParams({ term: String(id) })}
          />
        )}
      </Flex>

      <Typography.Text type="secondary">
        Tính điểm kiếm được (tổ chức, hỗ trợ, tham gia, điều chỉnh); điểm đã đổi quà không bị trừ.
      </Typography.Text>

      {terms.isError && <Alert type="error" title={errorMessage(terms.error)} />}
      {leaderboard.isError && <Alert type="error" title={errorMessage(leaderboard.error)} />}

      <Table
        rowKey="memberId"
        columns={columns}
        dataSource={leaderboard.data}
        // isLoading (không phải isPending): query đang tắt vì chưa có kỳ nào thì isPending vẫn true mãi
        loading={terms.isPending || leaderboard.isLoading}
        pagination={{ pageSize: 50, hideOnSinglePage: true }}
        scroll={{ x: "max-content" }}
        locale={{ emptyText: lifetime ? "Chưa ai có điểm" : "Kỳ này chưa ai có điểm" }}
      />
    </Flex>
  );
}
