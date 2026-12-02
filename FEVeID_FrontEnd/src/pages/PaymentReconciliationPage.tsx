import { Alert, Button, Flex, Segmented, Table, Tag, Tooltip, Typography } from "antd";
import type { TableColumnsType } from "antd";
import { useState } from "react";
import { Link } from "react-router";
import { errorMessage } from "../api/client";
import type { PaymentRegistrationSummary, PaymentTransactionFilter, PaymentTransactionResponse } from "../api/types";
import { formatVnd } from "../lib/money";
import { formatDateTime } from "../lib/time";
import { PAYMENT_FILTER_LABELS, PAYMENT_OUTCOME_TAGS, PAYMENT_RESOLUTION_LABELS } from "../payments/paymentLabels";
import { usePaymentTransactions } from "../payments/paymentQueries";
import { ResolvePaymentModal } from "../payments/ResolvePaymentModal";
import { REGISTRATION_STATUS_TAGS } from "../registrations/registrationLabels";

const PAGE_SIZE = 20;

// /app/payments (HR, BCN): đối soát giao dịch chuyển khoản không tự khớp được với vé (requirements 12.2, Bài 18.4)
export function PaymentReconciliationPage() {
  // Mặc định "Cần xử lý": đúng việc HR phải làm
  const [filter, setFilter] = useState<PaymentTransactionFilter>("NEEDS_REVIEW");
  const [page, setPage] = useState(1); // antd đếm từ 1, backend đếm từ 0
  const [selected, setSelected] = useState<PaymentTransactionResponse | null>(null);
  const transactions = usePaymentTransactions(filter, page - 1, PAGE_SIZE);

  // Xử lý hết các dòng của trang cuối ở "Cần xử lý" thì trang đó không còn → lùi về trang cuối còn lại
  // (cùng cách NotificationsPage)
  const totalPages = transactions.data?.totalPages ?? 0;
  if (!transactions.isPlaceholderData && totalPages > 0 && page > totalPages) {
    setPage(totalPages);
  }

  const columns: TableColumnsType<PaymentTransactionResponse> = [
    {
      title: "Nhận lúc",
      dataIndex: "receivedAt",
      width: 140,
      render: (iso: string) => formatDateTime(iso),
    },
    {
      title: "Số tiền",
      dataIndex: "amount",
      align: "right",
      width: 120,
      render: (amount: number) => <strong>{formatVnd(amount)}</strong>,
    },
    {
      title: "Nội dung chuyển khoản",
      dataIndex: "content",
      render: (_, row) => (
        <Flex vertical gap={4}>
          <Typography.Text style={{ wordBreak: "break-word" }}>{row.content || "—"}</Typography.Text>
          {row.paymentCode && <Typography.Text code>{row.paymentCode}</Typography.Text>}
        </Flex>
      ),
    },
    {
      title: "Kết quả",
      dataIndex: "outcome",
      width: 160,
      render: (_, row) => {
        const tag = PAYMENT_OUTCOME_TAGS[row.outcome];
        return (
          <Tooltip title={tag.hint}>
            <Tag color={tag.color}>{tag.label}</Tag>
          </Tooltip>
        );
      },
    },
    {
      title: "Đăng ký theo mã",
      key: "registration",
      render: (_, row) => <RegistrationCell registration={row.registration} />,
    },
    {
      title: "Xử lý",
      key: "resolution",
      width: 240,
      render: (_, row) => {
        if (row.needsReview) {
          return (
            <Button type="primary" size="small" onClick={() => setSelected(row)}>
              Xử lý
            </Button>
          );
        }
        if (!row.resolution) {
          return <Typography.Text type="secondary">Tự khớp</Typography.Text>;
        }
        return (
          <Flex vertical gap={2}>
            <Tag color="green" style={{ alignSelf: "flex-start" }}>
              {PAYMENT_RESOLUTION_LABELS[row.resolution]}
            </Tag>
            {row.resolvedRegistration && (
              <Typography.Text>
                → {row.resolvedRegistration.fullName} ({row.resolvedRegistration.paymentCode})
              </Typography.Text>
            )}
            <Typography.Text style={{ wordBreak: "break-word" }}>{row.resolutionNote}</Typography.Text>
            <Typography.Text type="secondary" style={{ fontSize: 12 }}>
              {row.resolvedByName} · {formatDateTime(row.resolvedAt)}
            </Typography.Text>
          </Flex>
        );
      },
    },
  ];

  return (
    <Flex vertical gap={16}>
      <Typography.Title level={3} style={{ margin: 0 }}>
        Đối soát thanh toán
      </Typography.Title>
      <Typography.Paragraph type="secondary" style={{ margin: 0 }}>
        Giao dịch chuyển khoản hệ thống không tự xác nhận được vé: sai số tiền, thiếu mã, tiền về sau khi hết hạn giữ
        chỗ... Xử lý xong (xác nhận đăng ký hoặc hoàn tiền ngoài hệ thống) thì ghi lại để cả nhóm cùng biết.
      </Typography.Paragraph>

      <Segmented
        value={filter}
        options={(Object.keys(PAYMENT_FILTER_LABELS) as PaymentTransactionFilter[]).map((value) => ({
          value,
          label: PAYMENT_FILTER_LABELS[value],
        }))}
        onChange={(value) => {
          setFilter(value);
          setPage(1);
        }}
        style={{ alignSelf: "flex-start" }}
      />

      {transactions.isError && <Alert type="error" title={errorMessage(transactions.error)} />}
      <Table
        rowKey="id"
        columns={columns}
        dataSource={transactions.data?.content ?? []}
        loading={transactions.isPending || transactions.isPlaceholderData}
        scroll={{ x: 1000 }}
        locale={{ emptyText: filter === "NEEDS_REVIEW" ? "Không có giao dịch nào cần xử lý" : "Chưa có giao dịch" }}
        pagination={{
          current: page,
          pageSize: PAGE_SIZE,
          total: transactions.data?.totalElements ?? 0,
          showSizeChanger: false,
          hideOnSinglePage: true,
          onChange: setPage,
        }}
      />

      {selected && <ResolvePaymentModal transaction={selected} onClose={() => setSelected(null)} />}
    </Flex>
  );
}

// Ai đăng ký sự kiện nào, giá vé bao nhiêu, đang ở trạng thái gì: đủ để so với số tiền mà không phải mở trang khác
function RegistrationCell({ registration }: { registration?: PaymentRegistrationSummary }) {
  if (!registration) {
    return <Typography.Text type="secondary">Không xác định</Typography.Text>;
  }
  const status = REGISTRATION_STATUS_TAGS[registration.status];
  return (
    <Flex vertical gap={2}>
      <Typography.Text>
        {registration.fullName}
        {!registration.member && <Typography.Text type="secondary"> (khách)</Typography.Text>}
      </Typography.Text>
      <Link to={`/app/events/${registration.eventId}`}>{registration.eventName}</Link>
      <Flex gap={4} align="center" wrap>
        <Typography.Text type="secondary">Vé {formatVnd(registration.amount)}</Typography.Text>
        <Tag color={status.color}>{status.label}</Tag>
      </Flex>
    </Flex>
  );
}
