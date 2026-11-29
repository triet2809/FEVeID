import { DownOutlined, PlusOutlined } from "@ant-design/icons";
import {
  Alert,
  App,
  Button,
  Dropdown,
  Flex,
  Input,
  Table,
  Tag,
  Tooltip,
  Typography,
} from "antd";
import type { TableColumnsType } from "antd";
import { useMemo, useState } from "react";
import { errorMessage } from "../../api/client";
import type { MemberResponse, MemberStatus } from "../../api/types";
import { ROLE_LABELS } from "../../auth/roles";
import { useCurrentUser } from "../../auth/useMe";
import { CreateAccountModal } from "../../members/CreateAccountModal";
import {
  ALLOWED_TRANSITIONS,
  MEMBER_STATUS_TAGS,
  normalizeForSearch,
} from "../../members/memberLabels";
import {
  useChangeMemberStatus,
  useMembers,
} from "../../members/memberQueries";

// /app/members (HR/BCN xem). Chỉ HR được tạo tài khoản và đổi trạng thái
// (khớp @PreAuthorize("hasRole('HR')") của POST /api/accounts/register và PATCH /api/members/{id}/status)
export function MemberListPage() {
  const me = useCurrentUser();
  const isHr = me.role === "HR";
  const members = useMembers();
  const changeStatus = useChangeMemberStatus();
  const { modal } = App.useApp();
  const [keyword, setKeyword] = useState("");
  const [creating, setCreating] = useState(false);

  // Lọc ngay trên trình duyệt: CLB vài trăm người, GET /api/members trả cả danh sách một lần.
  // useMemo ≈ cache kết quả: chỉ lọc lại khi danh sách hoặc từ khóa đổi, không phải mỗi lần vẽ lại
  const filtered = useMemo(() => {
    const q = normalizeForSearch(keyword.trim());
    if (!members.data || q === "") return members.data;
    return members.data.filter((m) =>
      [m.fullName, m.email, m.studentCode ?? ""].some((field) =>
        normalizeForSearch(field).includes(q),
      ),
    );
  }, [members.data, keyword]);

  const requestStatusChange = (member: MemberResponse, target: MemberStatus) => {
    const run = () => changeStatus.mutate({ memberId: member.id, status: target });
    // Loại khỏi CLB không quay lại được (DISQUALIFIED không chuyển sang đâu nữa) → hỏi lại trước
    if (target === "DISQUALIFIED") {
      modal.confirm({
        title: `Loại ${member.fullName} khỏi CLB?`,
        content:
          "Trạng thái \"Đã loại\" không thể đổi lại. Thành viên vẫn đăng nhập được nhưng không còn là thành viên CLB.",
        okText: "Loại khỏi CLB",
        okButtonProps: { danger: true },
        cancelText: "Hủy",
        onOk: run,
      });
    } else {
      run();
    }
  };

  // Khai báo cột (giống chọn field nào của DTO để hiện). render = cách vẽ ô từ một dòng dữ liệu
  const columns: TableColumnsType<MemberResponse> = [
    {
      title: "Họ tên",
      dataIndex: "fullName",
      sorter: (a, b) => a.fullName.localeCompare(b.fullName, "vi"),
    },
    { title: "Email", dataIndex: "email" },
    {
      title: "MSSV",
      dataIndex: "studentCode",
      render: (code?: string) => code ?? "—",
    },
    {
      title: "Trạng thái",
      dataIndex: "memberStatus",
      // Bộ lọc có sẵn của Table: bấm biểu tượng phễu trên tiêu đề cột
      filters: Object.entries(MEMBER_STATUS_TAGS).map(([value, tag]) => ({
        text: tag.label,
        value,
      })),
      onFilter: (value, member) => member.memberStatus === value,
      render: (status: MemberStatus) => (
        <Tag color={MEMBER_STATUS_TAGS[status].color}>
          {MEMBER_STATUS_TAGS[status].label}
        </Tag>
      ),
    },
    {
      title: "Vai trò",
      dataIndex: "role",
      render: (_, member) =>
        member.role === "MEMBER" ? (
          ROLE_LABELS.MEMBER
        ) : (
          <Tag color="purple">{ROLE_LABELS[member.role]}</Tag>
        ),
    },
  ];

  if (isHr) {
    columns.push({
      title: "Thao tác",
      key: "actions",
      render: (_, member) => {
        const targets = ALLOWED_TRANSITIONS[member.memberStatus];
        // Chặn HR lỡ tay đổi trạng thái của chính mình (vd tự loại mình). Backend chưa chặn trường hợp này
        if (member.id === me.id) {
          return (
            <Tooltip title="Không tự đổi trạng thái của chính mình">
              <Button size="small" disabled>
                Đổi trạng thái
              </Button>
            </Tooltip>
          );
        }
        return (
          <Dropdown
            disabled={targets.length === 0}
            trigger={["click"]}
            menu={{
              items: targets.map((target) => ({
                key: target,
                label: MEMBER_STATUS_TAGS[target].label,
                danger: target === "DISQUALIFIED",
              })),
              onClick: ({ key }) =>
                requestStatusChange(member, key as MemberStatus),
            }}
          >
            <Button size="small">
              Đổi trạng thái <DownOutlined />
            </Button>
          </Dropdown>
        );
      },
    });
  }

  return (
    <>
      <Flex
        justify="space-between"
        align="center"
        wrap
        gap={8}
        style={{ marginBottom: 16 }}
      >
        <Typography.Title level={3} style={{ margin: 0 }}>
          Thành viên
        </Typography.Title>
        {isHr && (
          <Button
            type="primary"
            icon={<PlusOutlined />}
            onClick={() => setCreating(true)}
          >
            Tạo tài khoản
          </Button>
        )}
      </Flex>

      <Flex gap={12} wrap align="center" style={{ marginBottom: 16 }}>
        <Input.Search
          allowClear
          placeholder="Tìm theo tên, email, MSSV (gõ không dấu cũng được)"
          style={{ maxWidth: 400 }}
          onChange={(e) => setKeyword(e.target.value)}
        />
        {members.isSuccess && (
          <Typography.Text type="secondary">
            {filtered?.length} / {members.data.length} thành viên
          </Typography.Text>
        )}
      </Flex>

      {members.isError && (
        <Alert
          type="error"
          title={errorMessage(members.error)}
          style={{ marginBottom: 16 }}
        />
      )}

      {/* scroll x: màn hình hẹp (điện thoại) thì cuộn ngang trong bảng thay vì vỡ trang */}
      <Table
        rowKey="id"
        columns={columns}
        dataSource={filtered}
        loading={members.isPending}
        pagination={{ pageSize: 20, hideOnSinglePage: true }}
        scroll={{ x: 800 }}
      />

      {isHr && (
        <CreateAccountModal open={creating} onClose={() => setCreating(false)} />
      )}
    </>
  );
}
