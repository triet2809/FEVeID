import { Alert, Flex, Spin, Typography } from "antd";
import { errorMessage } from "../api/client";
import { JourneyView } from "../journey/JourneyView";
import { useMyJourney } from "../journey/journeyQueries";

// /app/journey (mọi thành viên): hành trình của chính mình (requirements 2.3)
export function MyJourneyPage() {
  const journey = useMyJourney();

  return (
    <Flex vertical gap={16}>
      <Typography.Title level={3} style={{ margin: 0 }}>
        Hành trình của tôi
      </Typography.Title>
      {journey.isPending && <Spin />}
      {journey.isError && <Alert type="error" title={errorMessage(journey.error)} />}
      {journey.isSuccess && <JourneyView journey={journey.data} />}
    </Flex>
  );
}
