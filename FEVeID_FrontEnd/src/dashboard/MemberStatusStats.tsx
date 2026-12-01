import { Card, Col, Row, Statistic } from "antd";
import type { MemberStatusCount } from "../api/types";
import { MEMBER_STATUS_TAGS } from "../members/memberLabels";

// Một ô con số cho mỗi trạng thái (backend luôn trả đủ 4 trạng thái, kể cả 0, theo thứ tự cố định)
export function MemberStatusStats({ counts }: { counts: MemberStatusCount[] }) {
  return (
    <Row gutter={[16, 16]}>
      {counts.map((c) => (
        <Col key={c.status} xs={12} md={6}>
          <Card size="small">
            <Statistic title={MEMBER_STATUS_TAGS[c.status].label} value={c.count} />
          </Card>
        </Col>
      ))}
    </Row>
  );
}
