# TV1 – Tài khoản, phân quyền, quản lý dự án

**SRS:** 3.1, 3.2 · **Nhánh:** `feature/tv1` · **Migration:** V10–V19

## Phạm vi được sửa
- Backend: `auth/`, `user/`, `project/`, `config/`
- Desktop: `feature/auth/`, `feature/project/`, `api/AuthApi`, `api/ProjectApi` (+ `api/UserApi` mới)
- FXML: `view/auth/`, `view/project/`

## Việc cần làm
### Backend
1. `ProjectService`: CRUD phân công nhiệm vụ (`TestAssignment`) + endpoint trong `ProjectController`.
2. Kiểm tra quyền theo dự án: chỉ Admin, chủ dự án hoặc thành viên mới xem/sửa được dữ liệu của dự án.
   Viết một helper dùng chung (vd. `ProjectAccess.check(projectId)`) để các mảng khác gọi sau.
3. Sửa/xóa module; đổi mật khẩu (`/users/me/password`, kiểm tra mật khẩu cũ).
4. Validation (`@Valid`, `@NotBlank`, `@Email`...) cho request đăng ký, tạo dự án.

### Desktop
5. Màn hình đăng ký (từ màn hình đăng nhập).
6. Màn hình Dự án: thêm/sửa/xóa (dialog), quản lý thành viên, cây module, phân công.
7. Màn hình Quản lý tài khoản (chỉ Admin): danh sách, đổi vai trò, khóa/mở khóa.
8. Màn hình Thông tin cá nhân.
9. Ẩn/hiện mục menu trong `main.fxml` theo vai trò (`Session.hasRole`).

## Kiểm thử bắt buộc
- Đăng nhập sai mật khẩu, tài khoản bị khóa, trùng username/email.
- Người ngoài dự án truy cập dự án → 403.

## Hoàn thành
Theo mục "Hoàn thành khi" trong `CLAUDE.md`.
