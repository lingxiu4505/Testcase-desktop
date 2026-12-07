-- =====================================================================
-- TCM - Schema khoi tao (MySQL 8). Moi thay doi sau nay: tao V2__..., V3__...
-- KHONG sua file migration da chay tren moi truong chung.
-- =====================================================================

-- ---------- 3.1 Tai khoan ----------
CREATE TABLE users (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    email         VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,              -- BCrypt (NFR03)
    full_name     VARCHAR(120) NOT NULL,
    role          VARCHAR(20)  NOT NULL,              -- ADMIN | PROJECT_MANAGER | TESTER | DEVELOPER
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL
);

-- ---------- 3.2 Du an ----------
CREATE TABLE projects (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    code        VARCHAR(20)  NOT NULL UNIQUE,
    name        VARCHAR(200) NOT NULL,
    description TEXT,
    status      VARCHAR(20)  NOT NULL,
    owner_id    BIGINT       NOT NULL,
    start_date  DATE,
    end_date    DATE,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    CONSTRAINT fk_project_owner FOREIGN KEY (owner_id) REFERENCES users (id)
);

CREATE TABLE project_members (
    project_id BIGINT      NOT NULL,
    user_id    BIGINT      NOT NULL,
    joined_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (project_id, user_id),
    CONSTRAINT fk_pm_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_pm_user    FOREIGN KEY (user_id)    REFERENCES users (id)
);

CREATE TABLE modules (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id  BIGINT       NOT NULL,
    parent_id   BIGINT,
    name        VARCHAR(150) NOT NULL,
    description TEXT,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    CONSTRAINT fk_module_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_module_parent  FOREIGN KEY (parent_id)  REFERENCES modules (id)
);

-- Phan cong nhiem vu kiem thu
CREATE TABLE test_assignments (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id  BIGINT       NOT NULL,
    module_id   BIGINT,
    assignee_id BIGINT       NOT NULL,
    title       VARCHAR(200) NOT NULL,
    description TEXT,
    due_date    DATE,
    status      VARCHAR(20)  NOT NULL,                -- TODO | IN_PROGRESS | DONE
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    CONSTRAINT fk_ta_project  FOREIGN KEY (project_id)  REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_ta_module   FOREIGN KEY (module_id)   REFERENCES modules (id),
    CONSTRAINT fk_ta_assignee FOREIGN KEY (assignee_id) REFERENCES users (id)
);

-- ---------- 3.3 Yeu cau ----------
CREATE TABLE requirements (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id  BIGINT       NOT NULL,
    module_id   BIGINT,
    code        VARCHAR(30)  NOT NULL,
    title       VARCHAR(255) NOT NULL,
    content     MEDIUMTEXT   NOT NULL,
    source      VARCHAR(10)  NOT NULL,                -- MANUAL | WORD | PDF | TXT
    source_file VARCHAR(255),
    created_by  BIGINT       NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    UNIQUE KEY uk_requirement_code (project_id, code),
    CONSTRAINT fk_req_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_req_module  FOREIGN KEY (module_id)  REFERENCES modules (id),
    CONSTRAINT fk_req_creator FOREIGN KEY (created_by) REFERENCES users (id)
);

-- ---------- 3.4 + 3.5 Test Case ----------
CREATE TABLE test_cases (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id      BIGINT       NOT NULL,
    module_id       BIGINT,
    requirement_id  BIGINT,
    code            VARCHAR(30)  NOT NULL,
    name            VARCHAR(255) NOT NULL,
    precondition    TEXT,
    steps           TEXT         NOT NULL,
    test_data       TEXT,
    expected_result TEXT         NOT NULL,
    actual_result   TEXT,                             -- ket qua lan chay gan nhat
    priority        VARCHAR(10)  NOT NULL,
    status          VARCHAR(10)  NOT NULL DEFAULT 'NOT_RUN',
    type            VARCHAR(10),                      -- VALID | INVALID
    technique       VARCHAR(30),
    origin          VARCHAR(15)  NOT NULL,            -- MANUAL | AI_GENERATED | IMPORTED
    review_status   VARCHAR(10)  NOT NULL,            -- NFR08
    assignee_id     BIGINT,
    created_by      BIGINT       NOT NULL,
    created_at      DATETIME(6)  NOT NULL,
    updated_at      DATETIME(6)  NOT NULL,
    UNIQUE KEY uk_testcase_code (project_id, code),
    INDEX idx_tc_requirement (requirement_id),
    CONSTRAINT fk_tc_project     FOREIGN KEY (project_id)     REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_tc_module      FOREIGN KEY (module_id)      REFERENCES modules (id),
    CONSTRAINT fk_tc_requirement FOREIGN KEY (requirement_id) REFERENCES requirements (id) ON DELETE SET NULL,
    CONSTRAINT fk_tc_assignee    FOREIGN KEY (assignee_id)    REFERENCES users (id),
    CONSTRAINT fk_tc_creator     FOREIGN KEY (created_by)     REFERENCES users (id)
);

-- Lich su goi AI + ban nhap chua duyet
CREATE TABLE ai_generation_jobs (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id     BIGINT       NOT NULL,
    requirement_id BIGINT       NOT NULL,
    provider       VARCHAR(20)  NOT NULL,
    model          VARCHAR(60)  NOT NULL,
    techniques     VARCHAR(200) NOT NULL,
    prompt         MEDIUMTEXT   NOT NULL,
    raw_response   MEDIUMTEXT,
    status         VARCHAR(15)  NOT NULL,             -- SUCCESS | FAILED
    error_message  TEXT,
    created_by     BIGINT       NOT NULL,
    created_at     DATETIME(6)  NOT NULL,
    updated_at     DATETIME(6)  NOT NULL,
    CONSTRAINT fk_job_project     FOREIGN KEY (project_id)     REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_job_requirement FOREIGN KEY (requirement_id) REFERENCES requirements (id) ON DELETE CASCADE,
    CONSTRAINT fk_job_creator     FOREIGN KEY (created_by)     REFERENCES users (id)
);

-- ---------- 3.6 Thuc thi ----------
CREATE TABLE test_runs (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id  BIGINT       NOT NULL,
    name        VARCHAR(200) NOT NULL,
    description TEXT,
    status      VARCHAR(15)  NOT NULL,
    start_date  DATE,
    end_date    DATE,
    created_by  BIGINT       NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    CONSTRAINT fk_run_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_run_creator FOREIGN KEY (created_by) REFERENCES users (id)
);

-- Moi dong = 1 lan thuc thi 1 Test Case trong 1 Test Run (luu lich su)
CREATE TABLE test_results (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    test_run_id   BIGINT      NOT NULL,
    test_case_id  BIGINT      NOT NULL,
    tester_id     BIGINT,
    status        VARCHAR(10) NOT NULL DEFAULT 'NOT_RUN',
    actual_result TEXT,
    note          TEXT,
    executed_at   DATETIME(6),
    created_at    DATETIME(6) NOT NULL,
    updated_at    DATETIME(6) NOT NULL,
    INDEX idx_result_run_case (test_run_id, test_case_id),
    CONSTRAINT fk_res_run    FOREIGN KEY (test_run_id)  REFERENCES test_runs (id) ON DELETE CASCADE,
    CONSTRAINT fk_res_case   FOREIGN KEY (test_case_id) REFERENCES test_cases (id) ON DELETE CASCADE,
    CONSTRAINT fk_res_tester FOREIGN KEY (tester_id)    REFERENCES users (id)
);

-- ---------- 3.7 Loi ----------
CREATE TABLE bugs (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id         BIGINT       NOT NULL,
    code               VARCHAR(30)  NOT NULL,
    title              VARCHAR(255) NOT NULL,
    description        TEXT,
    steps_to_reproduce TEXT,
    severity           VARCHAR(10)  NOT NULL,
    priority           VARCHAR(10)  NOT NULL,
    status             VARCHAR(15)  NOT NULL,
    test_case_id       BIGINT,
    test_result_id     BIGINT,
    reporter_id        BIGINT       NOT NULL,
    assignee_id        BIGINT,
    created_at         DATETIME(6)  NOT NULL,
    updated_at         DATETIME(6)  NOT NULL,
    UNIQUE KEY uk_bug_code (project_id, code),
    CONSTRAINT fk_bug_project  FOREIGN KEY (project_id)     REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_bug_case     FOREIGN KEY (test_case_id)   REFERENCES test_cases (id) ON DELETE SET NULL,
    CONSTRAINT fk_bug_result   FOREIGN KEY (test_result_id) REFERENCES test_results (id) ON DELETE SET NULL,
    CONSTRAINT fk_bug_reporter FOREIGN KEY (reporter_id)    REFERENCES users (id),
    CONSTRAINT fk_bug_assignee FOREIGN KEY (assignee_id)    REFERENCES users (id)
);

CREATE TABLE bug_history (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    bug_id      BIGINT      NOT NULL,
    from_status VARCHAR(15),
    to_status   VARCHAR(15) NOT NULL,
    changed_by  BIGINT      NOT NULL,
    comment     TEXT,
    changed_at  DATETIME(6) NOT NULL,
    CONSTRAINT fk_bh_bug  FOREIGN KEY (bug_id)     REFERENCES bugs (id) ON DELETE CASCADE,
    CONSTRAINT fk_bh_user FOREIGN KEY (changed_by) REFERENCES users (id)
);

-- ---------- Tep dinh kem (anh minh chung cho ket qua test va bug) ----------
CREATE TABLE attachments (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_type   VARCHAR(20)  NOT NULL,               -- TEST_RESULT | BUG
    owner_id     BIGINT       NOT NULL,
    file_name    VARCHAR(255) NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    content_type VARCHAR(100),
    size_bytes   BIGINT       NOT NULL,
    uploaded_by  BIGINT       NOT NULL,
    created_at   DATETIME(6)  NOT NULL,
    updated_at   DATETIME(6)  NOT NULL,
    INDEX idx_attachment_owner (owner_type, owner_id),
    CONSTRAINT fk_att_user FOREIGN KEY (uploaded_by) REFERENCES users (id)
);
