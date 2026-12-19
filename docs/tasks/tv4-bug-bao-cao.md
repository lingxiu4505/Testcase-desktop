# TV4 – Quản lý lỗi, Dashboard & báo cáo

**SRS:** 3.7, 3.8 · **Nhánh:** `feature/tv4` · **Migration:** V40–V49
**Chạy sau khi** TV1, TV2 đã merge vào `main`.

## Phạm vi được sửa
- Backend: `bug/`, `report/`
- Desktop: `feature/bug/`, `feature/dashboard/`, `api/BugApi` (mới), `api/DashboardApi`
- FXML: `view/bug/`, `view/dashboard/`

## Dùng lại từ đợt 1
- Kiểm tra quyền theo dự án: inject `project.ProjectAccess` và gọi `check(projectId)` (xem) /
  `checkManage(projectId)` (PM/Admin) ở đầu mỗi method service – không tự viết lại.
- *(Cập nhật)* Admin chỉ **xem** dữ liệu nghiệp vụ. Ghi Test Case/Test Run dùng `TestCaseService.checkEdit`
  (PM, Tester); phân công/xóa Test Run dùng `ProjectAccess.checkProjectManager` (chỉ PM). Bảng đầy đủ: `docs/phan-quyen.md`.
- Yêu cầu và module: dùng `RequirementService`, `ProjectService` sẵn có (chỉ gọi, không sửa).

## Việc cần làm
### Backend
1. `BugService.create`: gắn `testCaseId`/`testResultId`, tự điền bước tái hiện từ Test Case.
2. Sửa Bug, xem chi tiết + lịch sử trạng thái (`BugHistory`), danh sách ảnh đính kèm.
3. Quyền: chỉ Developer được giao mới chuyển IN_PROGRESS/FIXED; Tester chuyển RETEST → CLOSED/REOPENED.
4. `ReportService`: tiến độ từng thành viên (Test Case được giao / đã thực thi), lỗi theo severity.
5. Xuất báo cáo kiểm thử ra Excel (POI): tổng quan, danh sách Test Case + kết quả, danh sách Bug.
6. Unit test vòng đời Bug (chuyển sai → lỗi 400) và số liệu Dashboard.

### Desktop
7. Màn hình Bug: bảng + lọc theo trạng thái/severity, tạo/sửa, phân công Developer,
   nút chuyển trạng thái chỉ hiện các bước hợp lệ (`BugStatus.nextStatuses()`), xem lịch sử, ảnh.
8. Dashboard: thêm BarChart lỗi theo severity, bảng tiến độ thành viên, nút "Xuất báo cáo" (lưu file).

## Hoàn thành
Theo mục "Hoàn thành khi" trong `CLAUDE.md`.
