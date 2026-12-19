# TV3 – Quản lý Test Case & thực thi kiểm thử

**SRS:** 3.5, 3.6 · **Nhánh:** `feature/tv3` · **Migration:** V30–V39
**Chạy sau khi** TV1, TV2 đã merge vào `main`.

## Phạm vi được sửa
- Backend: `testcase/` (gồm `excel/`), `testrun/`, `storage/`
- Desktop: `feature/testcase/`, `feature/testrun/`, `api/TestCaseApi`, `api/TestRunApi` (mới)
- FXML: `view/testcase/`, `view/testrun/`

## Dùng lại từ đợt 1
- Kiểm tra quyền theo dự án: inject `project.ProjectAccess` và gọi `check(projectId)` (xem) /
  `checkManage(projectId)` (PM/Admin) ở đầu mỗi method service – không tự viết lại.
- *(Cập nhật)* Admin chỉ **xem** dữ liệu nghiệp vụ. Ghi Test Case/Test Run dùng `TestCaseService.checkEdit`
  (PM, Tester); phân công/xóa Test Run dùng `ProjectAccess.checkProjectManager` (chỉ PM). Bảng đầy đủ: `docs/phan-quyen.md`.
- Yêu cầu và module: dùng `RequirementService`, `ProjectService` sẵn có (chỉ gọi, không sửa).

## Việc cần làm
### Backend
1. `TestCaseService`: sửa Test Case (PUT); tìm kiếm/lọc theo từ khóa, module, priority, status,
   assignee bằng `JpaSpecificationExecutor`; phân công Test Case cho Tester.
2. Sinh mã `TC-xxxx` an toàn (không trùng khi xóa/tạo đồng thời) – có thể cần migration.
3. Import Excel: map cột "Requirement ID" (mã yêu cầu) → `requirementId`; báo dòng lỗi thay vì bỏ qua im lặng.
4. Test Run: danh sách, đổi trạng thái (PLANNED → IN_PROGRESS → COMPLETED), lịch sử thực thi
   của 1 Test Case; trả `attachmentIds` trong `TestResultDto`.
5. Unit test import/export Excel (round-trip) và `TestRunService.record`.

### Desktop
6. Màn hình Test Case: bảng + bộ lọc + tìm kiếm, thêm/sửa/xóa, phân công, import/export Excel.
7. Màn hình Test Run: tạo đợt (chọn Test Case), thực thi từng case (nhập kết quả thực tế,
   chọn Pass/Fail/Blocked/Not Run, đính kèm ảnh), xem lịch sử.
8. Khi chọn Fail: nút "Tạo Bug" (gọi API Bug sẵn có, mở form điền sẵn thông tin).

## Hoàn thành
Theo mục "Hoàn thành khi" trong `CLAUDE.md`.
