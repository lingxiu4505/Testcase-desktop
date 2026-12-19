-- SRS 3.1, NFR03: Admin cap tai khoan, bo tu dang ky.
-- Tai khoan moi tao / vua dat lai mat khau phai doi mat khau truoc khi dung he thong.
-- Tai khoan dang co giu FALSE (DEFAULT) de khong bi chan dot ngot.
ALTER TABLE users ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT FALSE;
