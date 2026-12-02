import { useMutation } from "@tanstack/react-query";
import { Alert, App, Button, Card, Empty, Flex, Form, Input, Result, Select, Spin, Tag, Typography } from "antd";
import { errorMessage } from "../../api/client";
import type { ApplicationRequest, PublicRoundResponse } from "../../api/types";
import { formatDateTime, isFuture } from "../../lib/time";
import { submitApplication } from "../../recruitment/recruitmentApi";
import { useOpenRound } from "../../recruitment/recruitmentQueries";

// /recruitment (khách + member, trong PublicLayout): đợt tuyển CTV đang mở + form ứng tuyển không cần tài khoản
// (requirements 1). Bản gọn theo Ant Design; hiệu ứng làm cùng landing page ở Bài 14b
export function RecruitmentPage() {
  const round = useOpenRound();

  return (
    <Flex vertical gap={16} style={{ maxWidth: 720, margin: "0 auto" }}>
      <Typography.Title level={2} style={{ margin: 0 }}>
        Tuyển cộng tác viên
      </Typography.Title>
      {round.isPending && <Spin size="large" style={{ display: "block", margin: "64px auto" }} />}
      {round.isError && <Alert type="error" showIcon title={errorMessage(round.error)} />}
      {round.isSuccess &&
        (round.data ? (
          <RoundSection round={round.data} />
        ) : (
          <Empty description="Hiện CLB chưa mở đợt tuyển nào. Hãy theo dõi fanpage để nhận thông báo đợt tiếp theo." />
        ))}
    </Flex>
  );
}

function RoundSection({ round }: { round: PublicRoundResponse }) {
  return (
    <>
      <Card>
        <Typography.Title level={4} style={{ marginTop: 0 }}>
          {round.name}
        </Typography.Title>
        <Typography.Paragraph type="secondary">
          Nhận đơn từ {formatDateTime(round.opensAt)} đến {formatDateTime(round.closesAt)}
        </Typography.Paragraph>
        <Flex gap={8} wrap style={{ marginBottom: round.description ? 16 : 0 }}>
          {round.departments.map((d) => (
            <Tag key={d.id} color="blue">
              {d.name}
            </Tag>
          ))}
        </Flex>
        {round.description && (
          <Typography.Paragraph style={{ whiteSpace: "pre-wrap", marginBottom: 0 }}>{round.description}</Typography.Paragraph>
        )}
      </Card>

      {round.accepting ? (
        <ApplicationForm round={round} />
      ) : (
        <Alert
          type="info"
          showIcon
          title={
            isFuture(round.opensAt)
              ? `Đợt tuyển sẽ bắt đầu nhận đơn lúc ${formatDateTime(round.opensAt)}.`
              : "Đợt tuyển đã hết thời gian nhận đơn."
          }
        />
      )}
    </>
  );
}

// rules giống @NotBlank/@Email/@Pattern/@Size bên ApplicationRequest: báo lỗi ngay, khỏi đợi 400
function ApplicationForm({ round }: { round: PublicRoundResponse }) {
  const { message } = App.useApp();
  // Khách không có trang "đơn của tôi" → useMutation thẳng, nộp xong hiện màn hình cảm ơn (giống khách đăng ký sự kiện)
  const submit = useMutation({
    mutationFn: submitApplication,
    onError: (err) => message.error(errorMessage(err)),
  });

  if (submit.isSuccess) {
    return (
      <Result
        status="success"
        title="Đã nộp đơn ứng tuyển"
        subTitle={`CLB đã nhận đơn vào ${submit.data.departmentName}. Email xác nhận đã được gửi tới ${submit.data.email}; Ban Nhân sự sẽ liên hệ với bạn về các vòng tiếp theo.`}
      />
    );
  }

  return (
    <Card title="Đơn ứng tuyển">
      <Form<ApplicationRequest>
        layout="vertical"
        disabled={submit.isPending}
        // Chỉ một ban thì chọn sẵn
        initialValues={{ departmentId: round.departments.length === 1 ? round.departments[0].id : undefined }}
        onFinish={(values) => submit.mutate({ ...values, roundId: round.id })}
      >
        <Form.Item label="Ban mong muốn" name="departmentId" rules={[{ required: true, message: "Chọn ban mong muốn" }]}>
          <Select options={round.departments.map((d) => ({ value: d.id, label: d.name }))} />
        </Form.Item>
        <Form.Item
          label="Họ tên"
          name="fullName"
          rules={[
            { required: true, whitespace: true, message: "Nhập họ tên" },
            { max: 100, message: "Tối đa 100 ký tự" },
          ]}
        >
          <Input autoComplete="name" />
        </Form.Item>
        <Flex gap={16} wrap>
          <Form.Item
            label="Email"
            name="email"
            style={{ flex: "1 1 260px" }}
            rules={[
              { required: true, message: "Nhập email" },
              { type: "email", message: "Email không hợp lệ" },
            ]}
          >
            <Input autoComplete="email" />
          </Form.Item>
          <Form.Item
            label="Số điện thoại"
            name="phone"
            style={{ flex: "1 1 200px" }}
            rules={[
              { required: true, message: "Nhập số điện thoại" },
              {
                // Cùng luật với backend; bỏ dấu cách trước khi so (backend cũng bỏ)
                validator: (_, value?: string) =>
                  !value || /^(0|\+84)\d{9,10}$/.test(value.replace(/ /g, ""))
                    ? Promise.resolve()
                    : Promise.reject(new Error("Số điện thoại không hợp lệ")),
              },
            ]}
          >
            <Input autoComplete="tel" inputMode="tel" />
          </Form.Item>
        </Flex>
        <Flex gap={16} wrap>
          <Form.Item
            label="Trường"
            name="school"
            style={{ flex: "2 1 260px" }}
            rules={[
              { required: true, whitespace: true, message: "Nhập tên trường" },
              { max: 200, message: "Tối đa 200 ký tự" },
            ]}
          >
            <Input placeholder="Đại học FPT" />
          </Form.Item>
          <Form.Item
            label="MSSV (nếu có)"
            name="studentCode"
            style={{ flex: "1 1 160px" }}
            rules={[{ max: 20, message: "Tối đa 20 ký tự" }]}
          >
            <Input />
          </Form.Item>
        </Flex>
        <Flex gap={16} wrap>
          <Form.Item
            label="Ngành học"
            name="major"
            style={{ flex: "2 1 260px" }}
            rules={[
              { required: true, whitespace: true, message: "Nhập ngành học" },
              { max: 100, message: "Tối đa 100 ký tự" },
            ]}
          >
            <Input />
          </Form.Item>
          <Form.Item
            label="Khóa"
            name="cohort"
            style={{ flex: "1 1 160px" }}
            rules={[
              { required: true, whitespace: true, message: "Nhập khóa" },
              { max: 20, message: "Tối đa 20 ký tự" },
            ]}
          >
            <Input placeholder="K20" />
          </Form.Item>
        </Flex>
        <Form.Item
          label="Giới thiệu bản thân và lý do muốn tham gia ban"
          name="introduction"
          rules={[
            { required: true, whitespace: true, message: "Viết vài dòng giới thiệu" },
            { max: 3000, message: "Tối đa 3000 ký tự" },
          ]}
        >
          <Input.TextArea autoSize={{ minRows: 4, maxRows: 12 }} showCount maxLength={3000} />
        </Form.Item>
        <Form.Item
          label="Link CV / portfolio (nếu có)"
          name="cvUrl"
          rules={[
            { max: 500, message: "Tối đa 500 ký tự" },
            { pattern: /^https?:\/\/\S+$/, message: "Link phải bắt đầu bằng http:// hoặc https://" },
          ]}
        >
          <Input placeholder="https://drive.google.com/..." />
        </Form.Item>
        {/* Ô bẫy (honeypot): đẩy ra ngoài màn hình nên người thật không thấy, không bấm tới (tabIndex -1);
            bot tự điền mọi ô thì điền cả ô này → backend trả lời như thành công nhưng không lưu */}
        <div aria-hidden style={{ position: "absolute", left: -10000, width: 1, height: 1, overflow: "hidden" }}>
          <Form.Item label="Website" name="website">
            <Input tabIndex={-1} autoComplete="off" />
          </Form.Item>
        </div>

        <Button type="primary" htmlType="submit" size="large" block loading={submit.isPending}>
          Nộp đơn
        </Button>
      </Form>
    </Card>
  );
}
