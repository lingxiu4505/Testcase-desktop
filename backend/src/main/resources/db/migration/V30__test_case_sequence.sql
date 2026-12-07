-- TV3: bo dem sinh ma Test Case (TC-0001...) theo tung du an.
-- Khoa dong (SELECT ... FOR UPDATE) khi tao Test Case -> khong trung ma khi nhieu nguoi tao dong thoi;
-- bo dem chi tang, khong lui khi xoa Test Case -> khong cap lai ma cu.
-- Dong cua du an duoc tao tu dong o lan sinh ma dau tien.
CREATE TABLE test_case_sequences (
    project_id BIGINT PRIMARY KEY,
    next_value BIGINT NOT NULL,
    CONSTRAINT fk_tcseq_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE
);
