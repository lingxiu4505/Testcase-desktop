# Tài khoản và phân quyền

Tài liệu chuẩn về quyền theo vai trò. Code mới **phải** theo bảng này và dùng các hàm kiểm tra sẵn có, không tự viết lại.
Nguyên tắc chung: **Admin quản trị hệ thống** (tài khoản, dự án), **không làm chuyên môn kiểm thử**. Với dữ liệu nghiệp vụ (yêu cầu, Test Case, Test Run, Bug), Admin chỉ được xem.

## Tài khoản (SRS 3.1, NFR03)

- **Không có tự đăng ký.** `POST /auth/register` luôn trả 403 `REGISTRATION_DISABLED`.
- **Admin cấp tài khoản:** `POST /users` (username, email, họ tên, vai trò). Hệ thống sinh mật khẩu tạm 12 ký tự, có chữ hoa, chữ thường và số. Mật khẩu này chỉ trả về **một lần** trong `TemporaryPasswordResponse`.
- **Đặt lại mật khẩu:** `POST /users/{id}/reset-password` (chỉ Admin, không tự đặt lại cho chính mình). Hệ thống sinh mật khẩu tạm mới.
- **Bắt đổi mật khẩu:** cờ `users.must_change_password` (migration V50; tài khoản có sẵn mặc định là false). Khi cờ = true thì đăng nhập vẫn được, nhưng mọi API khác trả 403 `PASSWORD_CHANGE_REQUIRED`. Chỉ `PUT /users/me/password` và `/auth/**` được phép. Đổi mật khẩu xong thì cờ = false. Logic nằm trong `config/JwtAuthFilter`.
- **Tên đăng nhập** so trùng không phân biệt hoa thường, khi tạo tài khoản và khi đăng nhập.
- **Desktop:**
  - Không còn màn hình Đăng ký.
  - Màn hình Quản lý tài khoản có "Tạo tài khoản" (hiện mật khẩu tạm, có nút sao chép) và "Đặt lại mật khẩu".
  - Đăng nhập khi `mustChangePassword = true` thì chuyển thẳng tới `auth/change-password.fxml`.
- **Test:** tạo user bằng `ApiTestSupport.newUser(role)`. Hàm này dùng API Admin rồi đổi mật khẩu tạm sang `DEFAULT_PASSWORD`. Cần user chưa đổi mật khẩu thì dùng `createUserByAdmin(role)`.

## Bảng quyền trong dự án

Mọi thao tác dưới đây đều yêu cầu người dùng thuộc dự án (chủ dự án hoặc thành viên). Riêng Admin xem được mọi dự án.

| Thao tác | Admin | PM | Tester | Developer |
|---|---|---|---|---|
| Quản lý tài khoản (tạo, đặt lại mật khẩu, vai trò, khóa) | ✓ | ✗ | ✗ | ✗ |
| Tạo/sửa dự án, thành viên, module | ✓ | ✓ | ✗ | ✗ |
| Xem yêu cầu, Test Case, Test Run, Bug | ✓ | ✓ | ✓ | ✓ (*) |
| Import tài liệu, thêm, sửa yêu cầu | ✗ | ✓ | ✓ | ✗ |
| Xóa yêu cầu | ✗ | ✓ | ✗ | ✗ |
| Sinh và duyệt Test Case bằng AI | ✗ | ✓ | ✓ | ✗ |
| Thêm, sửa, xóa, import Test Case | ✗ | ✓ | ✓ | ✗ |
| Phân công Test Case | ✗ | ✓ | ✗ | ✗ |
| Tự nhận / trả lại Test Case (`/test-cases/claim`, `/release`) | ✗ | ✓ (**) | ✓ | ✗ |
| Tạo, chạy Test Run, ghi kết quả | ✗ | ✓ | ✓ | ✗ |
| Xóa Test Run | ✗ | ✓ | ✗ | ✗ |
| Tải lên minh chứng (ảnh, video) | ✗ | ✓ | ✓ | ✓ |
| Xóa minh chứng | ✗ | ✓ (mọi tệp) | tệp của mình | tệp của mình |
| Tạo Bug, phân công Developer, chuyển Kiểm thử lại / Đóng / Mở lại | ✗ | ✓ | ✓ | ✗ |
| Sửa nội dung Bug | ✗ | ✓ | người báo lỗi | ✗ |
| Chuyển Bug sang Đang xử lý / Đã sửa | ✗ | ✗ | ✗ | Developer được giao |

(*) Developer không có menu Sinh Test Case AI và Thực thi kiểm thử trên desktop.
(**) Backend cho PM gọi được (`checkEdit`), nhưng desktop chỉ hiện nút Nhận việc / Trả lại cho Tester; PM dùng nút Phân công.

Test Case do AI sinh: khi bấm Duyệt (`/ai/approve`), các Test Case vừa lưu tự giao cho chính người duyệt
(PM hoặc Tester đã sinh), giống như tự bấm Nhận việc (`TestCaseService.saveApprovedAiDrafts`).
Tester trả lại được bằng nút Trả lại, PM phân công lại được bằng nút Phân công.

## Kiểm tra quyền ở đâu

| Chỗ | Hàm | Dùng cho |
|---|---|---|
| `project/ProjectAccess` | `check` / `canView` | Xem dữ liệu dự án |
| | `checkManage` | Quản lý dự án (thành viên, module): Admin, PM |
| | `checkProjectManager` | Điều phối kiểm thử (phân công Test Case, xóa Test Run): chỉ PM |
| | `canEditRequirements`, `canDeleteRequirements`, `canUseAi` | `@PreAuthorize` của `RequirementController`, `AiController` |
| `testcase/TestCaseService` | `checkEdit` | Ghi Test Case và Test Run: PM, Tester (lỗi `TESTCASE_FORBIDDEN`) |
| `bug/BugService` | `requireQa`, chặn Admin trong `transition`, `update`, `attach` | Bug (lỗi `BUG_FORBIDDEN`) |
| `storage/FileStorageService` | chặn Admin trong `store`, `delete` | Minh chứng ảnh/video (lỗi `ATTACHMENT_FORBIDDEN`) |
| Desktop `feature/auth/MenuAccess`, `feature/bug/BugActions` | | Chỉ ẩn/hiện nút; backend vẫn kiểm tra lại |

`common/enums/BugActor` giữ nguyên quy tắc cũ, vì `common/` chỉ được thêm, không được đổi logic. Việc chặn Admin với Bug nằm trong `BugService` và `BugActions`.

## Minh chứng (ảnh, video) – SRS 3.6/3.7

- Quyền như bảng trên, áp dụng chung cho ảnh và video. Admin chỉ xem: tải lên/xóa → 403 `ATTACHMENT_FORBIDDEN` "Admin chỉ được xem minh chứng, …" (đính kèm qua API Bug → `BUG_FORBIDDEN`).
- Loại tệp nhận dạng bằng **magic bytes**, không tin đuôi tệp/Content-Type của client: PNG, JPEG, GIF, WEBP; WEBM (`1A 45 DF A3` và DocType `webm` – chặn Matroska `.mkv`); MP4 (`ftyp` ở byte 4–7 và brand MP4 ở byte 8–11). Từ chối `.mov` (brand `qt  `) và âm thanh có brand `M4A `/`M4B ` (tệp âm thanh dùng brand chung `isom`/`mp42` không phân biệt được chỉ bằng đầu tệp). `content_type` lưu DB theo loại nhận dạng được.
- Dung lượng: ảnh ≤ 20MB, video ≤ 100MB (kiểm trong `FileStorageService`, lỗi 413 `FILE_TOO_LARGE`, vd. "Video vượt quá 100MB (tệp của bạn: 135MB)"). Multipart đặt 100MB/105MB; vượt → 413 `FILE_TOO_LARGE` (`GlobalExceptionHandler`).
- `BugDto`/`TestResultDto` có thêm `attachments` (`AttachmentDto`: id, tên tệp, loại, dung lượng), vẫn giữ `attachmentIds`.
- Xóa minh chứng: người tải lên hoặc PM của dự án; người khác → 403 `ATTACHMENT_FORBIDDEN` "Chỉ người tải lên hoặc Project Manager của dự án được xóa minh chứng này". Minh chứng của kết quả thuộc đợt kiểm thử đã hoàn thành không xóa được (400 `RUN_COMPLETED`, kể cả PM). Hộp thoại "Lịch sử thực thi" chỉ xem, không có nút xóa. Tệp trên đĩa chỉ bị xóa sau khi transaction commit. `AttachmentDto.uploadedById` cho desktop biết ai được xóa.
- Desktop: nút "Thêm minh chứng..." và "Xóa minh chứng" (có hỏi xác nhận) bị khóa có tooltip nêu lý do (`BugActions.attachLockReason`, `EvidenceFiles.testRunLockReason`, `EvidenceFiles.deleteLockReason`). Bấm vào video (hoặc Enter) → tải về tệp tạm rồi mở bằng trình phát mặc định của máy; chỉ di chuyển lựa chọn bằng phím mũi tên thì không mở.

## AI

- Lỗi tạm thời 500/502/503/504 từ nhà cung cấp AI được tự gọi lại tối đa 2 lần (chờ 2s, 5s), trong ngân sách 20s. Backend chờ mỗi lần gọi tối đa `tcm.ai.timeout-seconds` (mặc định 180s); desktop chờ API `/ai/` 200s. Lỗi 429 không gọi lại.
- Model Gemini mặc định là `gemini-flash-lite-latest`, vì `gemini-2.0-flash` đã ngừng hoạt động. Đặt model khác bằng biến `GEMINI_MODEL`.
