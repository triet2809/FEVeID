import { ArrowLeftOutlined } from "@ant-design/icons";
import { Alert, Button, Flex, Spin, Typography } from "antd";
import { Link, useParams } from "react-router";
import { errorMessage } from "../../api/client";
import { JourneyView } from "../../journey/JourneyView";
import { useMemberJourney } from "../../journey/journeyQueries";

// /app/members/:id/journey (HR/BCN): hành trình của một thành viên, mở từ trang Thành viên.
// useParams ≈ @PathVariable: lấy :id trên URL (luôn là chuỗi → đổi sang số)
export function MemberJourneyPage() {
  const { id } = useParams();
  const journey = useMemberJourney(Number(id));

  return (
    <Flex vertical gap={16}>
      <Flex align="center" gap={8} wrap>
        <Link to="/app/members">
          <Button icon={<ArrowLeftOutlined />}>Thành viên</Button>
        </Link>
        <Typography.Title level={3} style={{ margin: 0 }}>
          Hành trình{journey.data ? `: ${journey.data.fullName}` : ""}
        </Typography.Title>
      </Flex>
      {journey.isPending && <Spin />}
      {journey.isError && <Alert type="error" title={errorMessage(journey.error)} />}
      {journey.isSuccess && <JourneyView journey={journey.data} />}
    </Flex>
  );
}
