# Hướng dẫn cho agent – dự án TCM

Đọc trước: `README.md` (cấu trúc, cách chạy) và `docs/SRS_Quan_ly_kiem_thu_AI.md` (yêu cầu).

## Phạm vi
- Chỉ sửa trong các package thuộc mảng được giao (xem bảng TV1–TV4 trong README).
- Cần thay đổi ở mảng khác → KHÔNG tự sửa, ghi lại trong báo cáo cuối để người điều phối xử lý.

## Code dùng chung
- `common/` (DTO, enum, ApiPaths): chỉ được THÊM field/enum/hằng mới.
  Không đổi tên, không xóa, không đổi thứ tự tham số record đã có.
- `pom.xml` gốc: không tự thêm dependency; đề xuất trong báo cáo.

## Database
- Không sửa `V1__init_schema.sql` hay migration đã có.
- Migration mới đặt trong `backend/src/main/resources/db/migration/`, dùng đúng khoảng số được giao:
  TV1: V10–V19 · TV2: V20–V29 · TV3: V30–V39 · TV4: V40–V49.
- Hibernate chạy `ddl-auto: validate` → entity phải khớp schema.
- Ngoại lệ đã dùng: `V50__user_must_change_password.sql` (cờ bắt đổi mật khẩu, theo yêu cầu người điều phối).

## Quy ước code
- Backend: mỗi feature gồm Entity, Repository, Service (`@Transactional`), Controller; lỗi nghiệp vụ ném `BusinessException`.
- URL REST lấy từ `ApiPaths`, không viết cứng.
- Desktop: gọi API qua lớp `*Api` + `FxAsync.run(...)`, không gọi HTTP trên UI thread.
- AI: API key chỉ ở backend; Test Case do AI sinh phải qua bước duyệt (NFR08).
- Phân quyền: theo `docs/phan-quyen.md`. Admin chỉ quản trị (tài khoản, dự án), chỉ **xem** dữ liệu nghiệp vụ.
  Không có tự đăng ký; test tạo user bằng `ApiTestSupport.newUser(role)` (qua API Admin).
- Comment/thông báo bằng tiếng Việt.

## Lệnh thường dùng
- Build + test toàn bộ: `./mvnw verify` (Windows CMD/PowerShell: `mvnw.cmd verify`)
- Chỉ backend: `./mvnw -pl backend -am verify`
- Chạy backend: `./mvnw -pl backend spring-boot:run`
- Chạy desktop: `./mvnw -pl desktop javafx:run`

## Hoàn thành khi
1. Xử lý hết `TODO(TVx)` của mảng mình.
2. Logic mới có unit test; `./mvnw verify` chạy xanh.
3. Commit trên nhánh của mình với message rõ ràng.
4. Báo cáo cuối: đã làm gì, file nào trong `common/`/migration bị đụng, việc còn tồn đọng.
