import { useMutation } from "@tanstack/react-query";
import {
  Alert,
  App,
  Button,
  Flex,
  Form,
  Input,
  Popconfirm,
  Result,
  Spin,
  Tag,
  Typography,
} from "antd";
import { useEffect, useRef, useState } from "react";
import { Link, useLocation } from "react-router";
import { errorMessage, HttpError } from "../api/client";
import type {
  GuestRegistrationRequest,
  MyRegistrationResponse,
  PublicEventResponse,
  RegistrationResponse,
} from "../api/types";
import { useMe } from "../auth/useMe";
import { formatVnd } from "../lib/money";
import { formatDateTime, isFuture } from "../lib/time";
import { PaymentInstructionsCard } from "../payments/PaymentInstructionsCard";
import {
  clearGuestPayment,
  loadGuestPayment,
  saveGuestPayment,
  type StoredGuestPayment,
} from "./guestPaymentStorage";
import { registerAsGuest, registerAsMember } from "./registrationApi";
import {
  isActiveRegistration,
  REGISTRATION_STATUS_TAGS,
} from "./registrationLabels";
import {
  useCancelRegistration,
  useGuestPaymentStatus,
  useMyRegistrations,
  useRegistrationMutation,
} from "./registrationQueries";

// Ô "Đăng ký tham gia" bên phải trang chi tiết. Ai đang xem quyết định hiện gì:
//   member (đã đăng nhập)      → nút Đăng ký / đã đăng ký + nút Hủy
//   khách + sự kiện PUBLIC     → form nhập họ tên, email, SĐT, MSSV
//   khách + sự kiện INTERNAL   → mời đăng nhập
// Backend vẫn kiểm tra lại mọi luật (giờ đăng ký, trùng, hết chỗ); ở đây chỉ để hiện cho đúng.
// Sự kiện có phí (Bài 18.5): đăng ký xong là PENDING_PAYMENT → hiện QR + đếm ngược, tự hỏi lại vài giây một lần,
// webhook nhận tiền xong thì màn hình tự chuyển sang "đã xác nhận"
export function RegistrationPanel({ event }: { event: PublicEventResponse }) {
  const me = useMe();
  const location = useLocation();

  if (me.isPending) {
    return <Spin />;
  }
  if (me.isSuccess) {
    return <MemberRegistration event={event} />;
  }
  if (event.visibility === "INTERNAL") {
    return (
      <Flex vertical gap={12}>
        <Typography.Text>
          Sự kiện này chỉ dành cho thành viên CLB.
        </Typography.Text>
        <Link to="/login" state={{ from: location.pathname }}>
          <Button type="primary" block>
            Đăng nhập để đăng ký
          </Button>
        </Link>
      </Flex>
    );
  }
  return <GuestRegistration event={event} />;
}

// Lý do không đăng ký được, dựa trên các field backend trả (registrationOpen đã tính sẵn)
function ClosedNotice({ event }: { event: PublicEventResponse }) {
  if (event.status === "COMPLETED") {
    return <Alert type="info" title="Sự kiện đã kết thúc" />;
  }
  if (isFuture(event.registrationOpensAt)) {
    return (
      <Alert
        type="info"
        title={`Mở đăng ký lúc ${formatDateTime(event.registrationOpensAt)}`}
      />
    );
  }
  return (
    <Alert
      type="warning"
      title={`Đã đóng đăng ký lúc ${formatDateTime(event.registrationClosesAt)}`}
    />
  );
}

function registerButtonText(event: PublicEventResponse, text: string): string {
  return event.price > 0 ? `${text} · ${formatVnd(event.price)}` : text;
}

// Lời báo sau khi bấm Đăng ký: sự kiện có phí thì mới chỉ giữ chỗ, chưa xong
function registeredMessage(registration: RegistrationResponse): string {
  return registration.status === "PENDING_PAYMENT"
    ? "Đã giữ chỗ, hãy chuyển khoản để hoàn tất"
    : "Đăng ký thành công";
}

// Tiền tới muộn vào danh sách đối soát của HR (Bài 18.4), HR xác nhận bằng mã của lần đăng ký MỚI
// → dặn đăng ký lại chứ đừng chuyển thêm
const LATE_PAYMENT_HINT =
  "Nếu bạn đã lỡ chuyển khoản, đừng chuyển thêm: hãy đăng ký lại rồi báo CLB mã thanh toán mới để được xác nhận bằng khoản tiền đã chuyển.";

// Báo "đã nhận tiền" đúng lúc đăng ký đang nhìn đổi từ PENDING_PAYMENT sang CONFIRMED.
// useRef ≈ một field của component: giữ id đang chờ qua các lần vẽ lại, đổi nó không làm vẽ lại
function usePaidNotice(current: MyRegistrationResponse | undefined) {
  const { message } = App.useApp();
  const waitingId = useRef<number | null>(null);
  const id = current?.id;
  const status = current?.status;

  useEffect(() => {
    if (status === "PENDING_PAYMENT") {
      waitingId.current = id ?? null;
      return;
    }
    if (id != null && id === waitingId.current && status === "CONFIRMED") {
      message.success("Đã nhận được tiền, vé của bạn đã được xác nhận");
    }
    waitingId.current = null; // đã xác nhận, hết hạn (không còn current) hoặc đã hủy
  }, [id, status, message]);
}

function MemberRegistration({ event }: { event: PublicEventResponse }) {
  const mine = useMyRegistrations(); // tự hỏi lại 5 giây/lần khi có đăng ký đang chờ thanh toán
  const register = useRegistrationMutation(
    () => registerAsMember(event.id),
    registeredMessage,
  );
  const cancel = useCancelRegistration();

  // Các đăng ký của mình cho sự kiện này, mới nhất trước (backend đã sắp xếp)
  const forEvent = mine.data?.filter((r) => r.event.id === event.id) ?? [];
  // Đăng ký còn hiệu lực (đăng ký đã hủy/hết hạn thì bỏ qua, được đăng ký lại)
  const current = forEvent.find((r) => isActiveRegistration(r.status));
  usePaidNotice(current); // hook phải gọi trước mọi lệnh return bên dưới (luật của React)

  if (mine.isPending) {
    return <Spin />;
  }
  if (mine.isError) {
    return <Alert type="error" title={errorMessage(mine.error)} />;
  }

  if (current) {
    const tag = REGISTRATION_STATUS_TAGS[current.status];
    const pending = current.status === "PENDING_PAYMENT";
    return (
      <Flex vertical gap={12}>
        <div>
          <Tag color={tag.color}>{tag.label}</Tag>
          <Typography.Text type="secondary">
            lúc {formatDateTime(current.createdAt)}
          </Typography.Text>
        </div>
        {pending && current.payment && (
          <PaymentInstructionsCard payment={current.payment} />
        )}
        {!pending && current.amount != null && (
          <Typography.Text type="secondary">
            Đã thanh toán {formatVnd(current.amount)}.
            {!current.cancellable &&
              " Muốn hủy vé, hãy liên hệ BCN để được hoàn tiền."}
          </Typography.Text>
        )}
        {/* cancellable do backend tính bằng đúng hàm mà API hủy dùng → nút hiện ra là bấm được */}
        {current.cancellable && (
          <Popconfirm
            title="Hủy đăng ký?"
            description={
              pending
                ? "Nếu bạn đã chuyển khoản, đừng hủy: đợi vài giây để hệ thống xác nhận"
                : "Chỗ của bạn sẽ được nhường cho người khác"
            }
            okText="Hủy đăng ký"
            okButtonProps={{ danger: true }}
            cancelText="Không"
            onConfirm={() => cancel.mutate(current.id)}
          >
            <Button danger block loading={cancel.isPending}>
              Hủy đăng ký
            </Button>
          </Popconfirm>
        )}
      </Flex>
    );
  }

  if (!event.registrationOpen) {
    return <ClosedNotice event={event} />;
  }
  return (
    <Flex vertical gap={12}>
      {/* Lần gần nhất hết 15 phút mà chưa thấy tiền */}
      {forEvent[0]?.status === "EXPIRED" && (
        <Alert
          type="warning"
          showIcon
          title="Lần đăng ký trước đã hết thời gian giữ chỗ"
          description={LATE_PAYMENT_HINT}
        />
      )}
      <Button
        type="primary"
        size="large"
        block
        loading={register.isPending} // đang gửi thì khóa nút, đỡ bấm nhiều lần (backend vẫn chặn trùng)
        onClick={() => register.mutate(undefined)}
      >
        {registerButtonText(event, "Đăng ký tham gia")}
      </Button>
    </Flex>
  );
}

function GuestRegistration({ event }: { event: PublicEventResponse }) {
  const { message } = App.useApp();
  const location = useLocation();
  // Đang chờ chuyển khoản. Lấy lại từ localStorage nếu khách vừa tải lại trang
  // (hàm trong useState chỉ chạy ở lần vẽ đầu, giống khởi tạo field trong constructor)
  const [waiting, setWaiting] = useState<StoredGuestPayment | null>(() =>
    loadGuestPayment(event.id),
  );
  // Khách không có "sự kiện của tôi" để tải lại → dùng useMutation thẳng, đăng ký xong hiện màn hình cảm ơn
  const register = useMutation({
    mutationFn: (request: GuestRegistrationRequest) =>
      registerAsGuest(event.id, request),
    onSuccess: (registration, request) => {
      if (registration.payment) {
        const value = { email: request.email, payment: registration.payment };
        saveGuestPayment(event.id, value);
        setWaiting(value);
      }
    },
    onError: (err) => message.error(errorMessage(err)),
  });

  if (waiting) {
    return (
      <GuestPayment
        eventId={event.id}
        waiting={waiting}
        onRestart={() => {
          clearGuestPayment(event.id);
          setWaiting(null);
          register.reset(); // về lại form trống
        }}
      />
    );
  }
  if (register.isSuccess) {
    return (
      <Result
        status="success"
        title="Đăng ký thành công"
        subTitle={`Đã ghi nhận đăng ký cho ${register.variables.email}`}
      />
    );
  }
  if (!event.registrationOpen) {
    return <ClosedNotice event={event} />;
  }

  return (
    // rules giống @NotBlank/@Email/@Pattern bên GuestRegistrationRequest: báo lỗi ngay, khỏi đợi 400
    <Form<GuestRegistrationRequest>
      layout="vertical"
      onFinish={(values) => register.mutate(values)}
      disabled={register.isPending}
    >
      <Form.Item
        label="Họ tên"
        name="fullName"
        rules={[
          { required: true, whitespace: true, message: "Hãy nhập họ tên" },
          { max: 100, message: "Tối đa 100 ký tự" },
        ]}
      >
        <Input autoComplete="name" />
      </Form.Item>
      <Form.Item
        label="Email"
        name="email"
        rules={[
          { required: true, message: "Hãy nhập email" },
          { type: "email", message: "Email không hợp lệ" },
        ]}
      >
        <Input autoComplete="email" />
      </Form.Item>
      <Form.Item
        label="Số điện thoại"
        name="phone"
        rules={[
          { required: true, message: "Hãy nhập số điện thoại" },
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
      <Form.Item
        label="MSSV hoặc trường"
        name="school"
        rules={[
          {
            required: true,
            whitespace: true,
            message: "Hãy nhập MSSV hoặc tên trường",
          },
          { max: 200, message: "Tối đa 200 ký tự" },
        ]}
      >
        <Input />
      </Form.Item>

      <Button
        type="primary"
        htmlType="submit"
        size="large"
        block
        loading={register.isPending}
      >
        {registerButtonText(event, "Đăng ký")}
      </Button>
      <Typography.Paragraph
        type="secondary"
        style={{ marginTop: 12, marginBottom: 0 }}
      >
        Là thành viên CLB?{" "}
        <Link to="/login" state={{ from: location.pathname }}>
          Đăng nhập
        </Link>{" "}
        để đăng ký bằng tài khoản.
      </Typography.Paragraph>
    </Form>
  );
}

// Màn hình QR của khách: hỏi trạng thái theo mã thanh toán 5 giây/lần cho tới khi hết PENDING_PAYMENT
function GuestPayment({
  eventId,
  waiting,
  onRestart,
}: {
  eventId: number;
  waiting: StoredGuestPayment;
  onRestart: () => void;
}) {
  const status = useGuestPaymentStatus(eventId, waiting.payment.paymentCode);
  const current = status.data?.status;
  // 404: mã không còn (vd dữ liệu bị xóa) → bỏ bản lưu tạm. Lỗi mạng thì giữ, lần hỏi sau có thể được
  const gone = status.error instanceof HttpError && status.error.status === 404;
  const finished = gone || (current != null && current !== "PENDING_PAYMENT");

  // Đã có kết quả cuối cùng → xóa bản lưu tạm (tải lại trang sẽ về form). Làm trong useEffect vì ghi
  // localStorage là "tác dụng phụ", không làm lúc đang vẽ
  useEffect(() => {
    if (finished) clearGuestPayment(eventId);
  }, [finished, eventId]);

  const restart = (
    <Button type="primary" onClick={onRestart}>
      Đăng ký lại
    </Button>
  );

  if (gone) {
    return (
      <Result
        status="warning"
        title="Không tìm thấy lượt đăng ký này"
        extra={restart}
      />
    );
  }
  if (current === "CONFIRMED" || current === "CHECKED_IN") {
    return (
      <Result
        status="success"
        title="Đã nhận tiền, vé đã được xác nhận"
        subTitle={`Vé gắn với email ${waiting.email}. Email xác nhận sẽ được gửi tới địa chỉ này.`}
      />
    );
  }
  if (current === "EXPIRED") {
    return (
      <Result
        status="warning"
        title="Đã hết thời gian giữ chỗ"
        subTitle={LATE_PAYMENT_HINT}
        extra={restart}
      />
    );
  }
  if (current != null && current !== "PENDING_PAYMENT") {
    return (
      <Result
        status="info"
        title={REGISTRATION_STATUS_TAGS[current].label}
        extra={restart}
      />
    );
  }

  // Đang chờ (hoặc chưa hỏi xong lần đầu): hiện luôn QR đã có trong tay, khỏi đợi
  return (
    <Flex vertical gap={12}>
      <div>
        <Tag color={REGISTRATION_STATUS_TAGS.PENDING_PAYMENT.color}>
          {REGISTRATION_STATUS_TAGS.PENDING_PAYMENT.label}
        </Tag>
        <Typography.Text type="secondary">cho {waiting.email}</Typography.Text>
      </div>
      {status.isError && (
        <Alert type="warning" title="Mất kết nối, đang thử lại..." />
      )}
      <PaymentInstructionsCard payment={waiting.payment} />
    </Flex>
  );
}
