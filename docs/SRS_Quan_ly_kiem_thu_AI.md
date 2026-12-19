# ĐẶC TẢ YÊU CẦU PHẦN MỀM (SRS)

## 1. Giới thiệu đề tài

**Tên đề tài:** Xây dựng ứng dụng Desktop hỗ trợ quản lý kiểm thử phần mềm và tự động sinh Test Case bằng AI.

**Mục tiêu:** Hỗ trợ Tester quản lý dự án kiểm thử, tự động sinh Test Case từ tài liệu yêu cầu bằng AI, quản lý lỗi và thống kê kết quả kiểm thử, giảm thời gian thiết kế Test Case.

**Phạm vi:** Kiểm thử thủ công (Manual Testing), không yêu cầu mã nguồn sản phẩm, không trực tiếp thực thi kiểm thử tự động.

## 2. Đối tượng sử dụng

  ----------------------------------------------------------------------------------------------
  Tác nhân                            Vai trò
  ----------------------------------- ----------------------------------------------------------
  Admin                               Quản lý tài khoản và hệ thống; chỉ xem dữ liệu kiểm thử

  Project Manager                     Quản lý dự án, thành viên, phân công và theo dõi tiến độ

  Tester                              Sinh Test Case, thực hiện kiểm thử và báo cáo lỗi

  Developer                           Tiếp nhận, xử lý lỗi và cập nhật trạng thái
  ----------------------------------------------------------------------------------------------

## 3. Yêu cầu chức năng

### 3.1. Quản lý tài khoản

-   Admin cấp tài khoản (hệ thống sinh mật khẩu tạm, người dùng phải đổi mật khẩu ở lần đăng nhập đầu); không có tự đăng ký.
-   Đăng nhập, đăng xuất.
-   Cập nhật thông tin cá nhân.
-   Phân quyền người dùng.
-   Quản lý danh sách tài khoản.

### 3.2. Quản lý dự án

-   Tạo, sửa, xóa dự án.
-   Thêm hoặc xóa thành viên khỏi dự án.
-   Phân công nhiệm vụ kiểm thử.
-   Quản lý các module chức năng của sản phẩm.
-   Theo dõi tiến độ kiểm thử.

### 3.3. Quản lý yêu cầu phần mềm

-   Nhập yêu cầu chức năng trực tiếp.
-   Import tài liệu Word, PDF, TXT.
-   Thêm, sửa, xóa yêu cầu.
-   Phân loại yêu cầu theo module.
-   Liên kết yêu cầu với Test Case tương ứng.

### 3.4. Tự động sinh Test Case bằng AI

Đây là chức năng trọng tâm của đề tài.

-   Gửi nội dung yêu cầu phần mềm đến AI thông qua API.
-   Cho phép lựa chọn kỹ thuật kiểm thử: phân vùng tương đương (EP), phân tích giá trị biên (BVA), bảng quyết định (Decision Table), chuyển đổi trạng thái (State Transition).
-   Sinh trường hợp kiểm thử hợp lệ và không hợp lệ.
-   Cho phép chỉnh sửa, duyệt hoặc yêu cầu AI sinh lại Test Case.
-   Lưu Test Case đã được duyệt vào dự án.

  Trường dữ liệu    Ý nghĩa
  ----------------- -------------------------
  Test Case ID      Mã trường hợp kiểm thử
  Test Case Name    Tên trường hợp kiểm thử
  Requirement ID    Mã yêu cầu liên quan
  Precondition      Điều kiện tiên quyết
  Test Steps        Các bước kiểm thử
  Test Data         Dữ liệu kiểm thử
  Expected Result   Kết quả mong đợi
  Actual Result     Kết quả thực tế
  Priority          Mức độ ưu tiên
  Status            Trạng thái kiểm thử

### 3.5. Quản lý Test Case

-   Thêm, sửa, xóa Test Case thủ công.
-   Tìm kiếm, lọc Test Case.
-   Phân loại Test Case theo module.
-   Phân công Test Case cho Tester.
-   Import và export Test Case bằng Excel.

### 3.6. Quản lý thực thi kiểm thử

-   Tạo đợt kiểm thử (Test Run).
-   Lựa chọn các Test Case cần thực hiện.
-   Tester thực hiện kiểm thử trên sản phẩm thực tế.
-   Nhập kết quả thực tế.
-   Cập nhật trạng thái: Pass, Fail, Blocked, Not Run.
-   Đính kèm hình ảnh minh chứng.
-   Lưu lịch sử kiểm thử.

### 3.7. Quản lý lỗi (Bug Tracking)

-   Tạo Bug Report từ Test Case bị Fail.
-   Mô tả lỗi và các bước tái hiện lỗi.
-   Thiết lập Severity và Priority.
-   Đính kèm hình ảnh minh chứng.
-   Phân công Developer xử lý lỗi.
-   Cập nhật trạng thái lỗi.

``` mermaid
flowchart TD
 A[New] --> B[Assigned] --> C[In Progress] --> D[Fixed] --> E[Retest]
 E -->|Pass| F[Closed]
 E -->|Fail| G[Reopened] --> C
```

### 3.8. Thống kê và báo cáo

-   Thống kê tổng số Test Case.
-   Thống kê tỷ lệ Pass/Fail.
-   Thống kê số lượng lỗi theo mức độ nghiêm trọng.
-   Theo dõi tiến độ kiểm thử của từng thành viên.
-   Thống kê độ bao phủ yêu cầu (Requirement Coverage).
-   Xuất báo cáo kiểm thử.

Ví dụ Dashboard (số liệu minh họa): 150 Test Case, tiến độ thực thi 80%, 25 lỗi, độ bao phủ yêu cầu 92%. Trong đó: 90 Pass, 25 Fail, 5 Blocked, 30 Not Run.

## 4. Yêu cầu phi chức năng

  -------------------------------------------------------------------------------------------------------------------
  Mã                      Yêu cầu                 Mô tả
  ----------------------- ----------------------- -------------------------------------------------------------------
  NFR01                   Nền tảng                Ứng dụng Desktop chạy trên Windows

  NFR02                   Hiệu năng               Các thao tác thông thường phản hồi trong vòng 2 giây

  NFR03                   Bảo mật                 Băm mật khẩu, bảo vệ API Key và phân quyền truy cập

  NFR04                   Khả dụng                Giao diện trực quan, dễ sử dụng

  NFR05                   Toàn vẹn dữ liệu        Dữ liệu được lưu trữ nhất quán

  NFR06                   Khả năng mở rộng        Dễ bổ sung chức năng và thay đổi AI API

  NFR07                   Xử lý ngoại lệ          Thông báo khi mất kết nối mạng hoặc AI API gặp lỗi

  NFR08                   Độ tin cậy của AI       Test Case do AI sinh phải được người dùng duyệt trước khi sử dụng
  -------------------------------------------------------------------------------------------------------------------

## 5. Quy trình hoạt động của hệ thống

``` mermaid
flowchart TD
 A[Tạo dự án kiểm thử] --> B[Nhập tài liệu đặc tả yêu cầu]
 B --> C[AI phân tích yêu cầu và sinh Test Case]
 C --> D[Tester kiểm tra, chỉnh sửa và duyệt]
 D --> E[Tester kiểm thử sản phẩm thực tế]
 E --> F{Kết quả kiểm thử}
 F -->|Pass| G[Lưu kết quả]
 F -->|Fail| H[Tạo Bug Report]
 G --> I[Thống kê và xuất báo cáo]
 H --> I
```

## 6. Công nghệ đề xuất

  Thành phần         Công nghệ
  ------------------ ----------------------------
  Desktop            JavaFX
  Backend            Spring Boot
  Database           MySQL
  AI                 Gemini API hoặc OpenAI API
  Đọc tài liệu       Apache POI, Apache PDFBox
  Giao tiếp          REST API
  Quản lý mã nguồn   GitHub

## 7. Phân chia công việc cho nhóm 4 người

  Thành viên     Công việc
  -------------- ----------------------------------------------
  Thành viên 1   Quản lý tài khoản, phân quyền, quản lý dự án
  Thành viên 2   Quản lý yêu cầu, tích hợp AI sinh Test Case
  Thành viên 3   Quản lý Test Case, thực thi kiểm thử
  Thành viên 4   Quản lý lỗi, Dashboard và xuất báo cáo

**Điểm nổi bật:** Hỗ trợ toàn bộ quy trình kiểm thử thủ công, từ phân tích yêu cầu, sinh Test Case bằng AI đến quản lý lỗi và đánh giá chất lượng sản phẩm. Nhóm không cần tự huấn luyện mô hình AI mà chỉ cần tích hợp API và xây dựng prompt phù hợp.

**Lưu ý:** Công nghệ, phân quyền và các chức năng nâng cao là đề xuất, có thể điều chỉnh theo thời gian thực hiện đồ án.
