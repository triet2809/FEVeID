-- Tuyển CTV (requirements.md 1, 4.2, Bài 20): HR mở đợt tuyển, khách nộp đơn không cần tài khoản.
CREATE TABLE recruitment_rounds(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(5000),
    -- Nhận đơn khi is_open = TRUE và opens_at <= bây giờ < closes_at
    opens_at TIMESTAMPTZ NOT NULL,
    closes_at TIMESTAMPTZ NOT NULL,
    -- HR mở/đóng tay. Đợt đang mở là đợt hiện trên trang công khai /recruitment
    is_open BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_recruitment_rounds_time CHECK (closes_at > opens_at)
);

-- Cùng lúc chỉ một đợt mở (chốt 03/12): mọi dòng trong index này đều có is_open = TRUE, UNIQUE -> tối đa một dòng.
-- 2 HR cùng bấm mở 2 đợt khác nhau thì người sau vấp index này (service đổi thành 409)
CREATE UNIQUE INDEX uq_recruitment_rounds_one_open ON recruitment_rounds (is_open) WHERE is_open;

-- Các ban đang tuyển trong đợt
CREATE TABLE recruitment_round_departments(
    round_id BIGINT NOT NULL REFERENCES recruitment_rounds(id) ON DELETE CASCADE,
    department_id BIGINT NOT NULL REFERENCES departments(id),
    PRIMARY KEY (round_id, department_id)
);

CREATE TABLE recruitment_applications(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    round_id BIGINT NOT NULL REFERENCES recruitment_rounds(id),
    -- Một ban mong muốn (chốt 03/12). Trỏ thẳng departments: HR bỏ ban khỏi đợt sau khi đã có đơn thì đơn vẫn còn
    department_id BIGINT NOT NULL REFERENCES departments(id),
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    -- MSSV: tùy chọn, ứng viên trường khác có thể không có
    student_code VARCHAR(20),
    school VARCHAR(200) NOT NULL,
    major VARCHAR(100) NOT NULL,
    -- Khóa, vd "K19"
    cohort VARCHAR(20) NOT NULL,
    -- Giới thiệu bản thân + lý do muốn vào ban (không có câu hỏi riêng theo ban, chốt 03/12)
    introduction VARCHAR(3000) NOT NULL,
    cv_url VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'APPLIED',
    -- Ghi chú nội bộ của HR/BCN, ứng viên không thấy
    note VARCHAR(2000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_recruitment_applications_status CHECK (status IN
        ('APPLIED', 'SCREENING', 'INTERVIEW', 'PASSED', 'REJECTED'))
);

-- Mỗi email nộp một đơn mỗi đợt (không phân biệt hoa thường)
CREATE UNIQUE INDEX uq_recruitment_applications_round_email ON recruitment_applications (round_id, lower(email));
-- Danh sách đơn của một đợt, lọc theo ban
CREATE INDEX idx_recruitment_applications_round_department ON recruitment_applications (round_id, department_id);
