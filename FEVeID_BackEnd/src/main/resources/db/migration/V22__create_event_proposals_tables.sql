-- Event Proposal (requirements.md 2.5, 5.3, Bài 19): thành viên đề xuất tổ chức sự kiện, BCN duyệt.
-- DRAFT -> SUBMITTED -> UNDER_REVIEW -> APPROVED / REJECTED, hoặc REVISION_REQUIRED (sửa rồi gửi lại -> SUBMITTED)
CREATE TABLE event_proposals(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    proposer_member_id BIGINT NOT NULL REFERENCES members(id),
    title VARCHAR(200) NOT NULL,
    -- Bản nháp được để trống; lúc gửi mới bắt buộc mục tiêu, kế hoạch, thời gian, địa điểm (kiểm tra ở service)
    objective VARCHAR(2000),
    plan_description TEXT,
    expected_start_at TIMESTAMPTZ,
    expected_end_at TIMESTAMPTZ,
    expected_location VARCHAR(300),
    expected_participants INTEGER,
    -- Ngân sách dự kiến theo đồng
    estimated_budget BIGINT,
    -- Ban phụ trách chính (sự kiện vẫn thuộc cả CLB, xem requirements 6)
    department_id BIGINT REFERENCES departments(id),
    -- Link Google Drive/Docs của file kế hoạch (chốt 03/12: không upload file)
    plan_document_url VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    -- Lần gửi gần nhất (gửi lại sau REVISION_REQUIRED thì cập nhật). NULL = chưa gửi lần nào
    submitted_at TIMESTAMPTZ,
    -- BCN đã bấm "Nhận duyệt" lần gần nhất
    reviewer_member_id BIGINT REFERENCES members(id),
    -- Sự kiện DRAFT tạo ra khi duyệt. Xóa bản nháp sự kiện đó thì đề xuất vẫn APPROVED, chỉ mất liên kết
    event_id BIGINT UNIQUE REFERENCES events(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_event_proposals_status CHECK (status IN
        ('DRAFT', 'SUBMITTED', 'UNDER_REVIEW', 'APPROVED', 'REJECTED', 'REVISION_REQUIRED')),
    CONSTRAINT chk_event_proposals_time CHECK (expected_end_at > expected_start_at),
    CONSTRAINT chk_event_proposals_participants CHECK (expected_participants IS NULL OR expected_participants > 0),
    CONSTRAINT chk_event_proposals_budget CHECK (estimated_budget IS NULL OR estimated_budget >= 0),
    -- Bản nháp chưa từng gửi; mọi trạng thái khác đều đã gửi ít nhất một lần
    CONSTRAINT chk_event_proposals_submitted CHECK ((status = 'DRAFT') = (submitted_at IS NULL)),
    -- Chỉ đề xuất đã duyệt mới có sự kiện (ngược lại không bắt buộc: sự kiện có thể đã bị xóa)
    CONSTRAINT chk_event_proposals_event CHECK (event_id IS NULL OR status = 'APPROVED')
);

-- "Đề xuất của tôi"
CREATE INDEX idx_event_proposals_proposer ON event_proposals (proposer_member_id);
-- Danh sách của BCN lọc theo trạng thái
CREATE INDEX idx_event_proposals_status ON event_proposals (status);

-- Lịch sử các lần BCN ra quyết định (chỉ thêm, không sửa): người đề xuất xem lại mọi lần góp ý,
-- kể cả các vòng "yêu cầu chỉnh sửa" trước đó
CREATE TABLE proposal_reviews(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    proposal_id BIGINT NOT NULL REFERENCES event_proposals(id) ON DELETE CASCADE,
    reviewer_member_id BIGINT NOT NULL REFERENCES members(id),
    decision VARCHAR(20) NOT NULL,
    feedback VARCHAR(2000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_proposal_reviews_decision CHECK (decision IN ('APPROVED', 'REJECTED', 'REVISION_REQUIRED')),
    -- Từ chối / yêu cầu sửa phải nói lý do
    CONSTRAINT chk_proposal_reviews_feedback CHECK (decision = 'APPROVED' OR feedback IS NOT NULL)
);

CREATE INDEX idx_proposal_reviews_proposal ON proposal_reviews (proposal_id, created_at);
