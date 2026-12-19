# TCM – Quản lý kiểm thử & sinh Test Case bằng AI

Ứng dụng desktop (JavaFX) và REST API (Spring Boot) hỗ trợ kiểm thử thủ công: quản lý dự án, yêu cầu, Test Case (sinh bằng AI), thực thi, lỗi và báo cáo.
Đặc tả yêu cầu: [docs/SRS_Quan_ly_kiem_thu_AI.md](docs/SRS_Quan_ly_kiem_thu_AI.md)

## Cấu trúc monorepo

```
.
├── pom.xml                  # Maven parent: quản lý version, khai báo 3 module
├── mvnw, mvnw.cmd, .mvn/    # Maven Wrapper: không cần cài Maven
├── docker-compose.yml       # MySQL 8 cho dev
├── .env.example             # Biến môi trường mẫu (DB, JWT, AI key)
├── docs/                    # SRS, tài liệu thiết kế, báo cáo
├── .github/                 # CI (build trên Windows), PR template
│
├── common/                  # dùng chung backend ↔ desktop (không phụ thuộc Spring/JavaFX)
│   └── com/tcm/common/
│       ├── api/             # ApiPaths (URL REST), ApiError, PageResponse
│       ├── dto/             # UserDto, ProjectDto, RequirementDto, TestCaseDto, BugDto, DashboardDto...
│       └── enums/           # Role, TestStatus, BugStatus (có luật chuyển trạng thái), TestTechnique...
│
├── backend/                 # Spring Boot REST API, tổ chức theo FEATURE
│   ├── com/tcm/backend/
│   │   ├── config/          # Security, JWT, TcmProperties                  
│   │   ├── shared/          # BaseEntity, BusinessException, xử lý lỗi chung
│   │   ├── auth/  user/  project/                                          # SRS 3.1, 3.2
│   │   ├── requirement/     # + parser/ Word (POI), PDF (PDFBox), TXT       SRS 3.3
│   │   ├── ai/              # AiProvider + provider/ Gemini, OpenAI         SRS 3.4
│   │   ├── testcase/        # + excel/ import/export                        SRS 3.5
│   │   ├── testrun/         # Test Run, kết quả, lịch sử                    SRS 3.6
│   │   ├── storage/         # Ảnh minh chứng                               
│   │   ├── bug/             # Bug + BugHistory, vòng đời trạng thái         SRS 3.7
│   │   └── report/          # Dashboard, xuất báo cáo                      ( SRS 3.8
│   └── resources/
│       ├── application.yml
│       ├── db/migration/    # Flyway: V1__init_schema.sql, V2__..., ...
│       └── prompts/         # Prompt template cho AI (sửa prompt không cần sửa code)
│
└── desktop/                 # JavaFX client
    ├── com/tcm/desktop/
    │   ├── Launcher, DesktopApp, AppConfig
    │   ├── api/             # ApiClient (HttpClient + JWT) và *Api cho từng feature
    │   ├── session/         # Người dùng đăng nhập, dự án đang chọn
    │   ├── navigation/      # View (enum màn hình) + Navigator
    │   ├── util/            # FxAsync (gọi API không treo UI), Alerts
    │   └── feature/{auth, project, requirement, aigen, testcase, testrun, bug, dashboard}/
    └── resources/com/tcm/desktop/
        ├── view/<feature>/*.fxml
        └── css/app.css
```

Mỗi mảng chức năng nằm trong package feature riêng ở cả backend lẫn desktop. Bảng dưới nhóm các package theo cách chia việc TV1–TV4 trong SRS mục 7; nếu làm một mình, có thể dùng bảng này làm thứ tự triển khai.

| Thành viên | Backend | Desktop |
|---|---|---|
| TV1 | `auth`, `user`, `project`, `config` | `feature/auth`, `feature/project` |
| TV2 | `requirement`, `ai`, `prompts/` | `feature/requirement`, `feature/aigen` |
| TV3 | `testcase`, `testrun`, `storage` | `feature/testcase`, `feature/testrun` |
| TV4 | `bug`, `report` | `feature/bug`, `feature/dashboard` |

## Chạy dự án

Yêu cầu: JDK 17+, Docker Desktop (hoặc MySQL 8 cài sẵn).

```bash
cp .env.example .env              # điền GEMINI_API_KEY hoặc OPENAI_API_KEY
docker compose up -d              # MySQL

./mvnw verify                     # build + test toàn bộ
./mvnw -pl backend spring-boot:run          # API tại http://localhost:8080
./mvnw -pl desktop javafx:run               # mở ứng dụng desktop
```

> Backend tự đọc file `.env` ở thư mục gốc (khai báo `spring.config.import` trong `application.yml`; không áp dụng cho profile `test`).
> Biến môi trường thật (IDE *Run Configuration*, `setx`, `set`/`export`) được ưu tiên hơn giá trị trong `.env`.
> Viết `KEY=value`, không bọc giá trị trong dấu nháy.
> Trên Windows CMD/PowerShell dùng `mvnw.cmd` thay cho `./mvnw`.

Lần chạy đầu tiên backend tự tạo tài khoản **admin / admin123** (đổi bằng biến `ADMIN_PASSWORD`).

> Model Gemini mặc định là `gemini-flash-lite-latest` (`gemini-2.0-flash` đã ngừng hoạt động). Đổi bằng biến `GEMINI_MODEL`.

## Tài khoản và phân quyền

- Không có tự đăng ký. **Admin cấp tài khoản** ở màn hình Quản lý tài khoản, hệ thống sinh mật khẩu tạm (hiện một lần). Người dùng phải đổi mật khẩu ở lần đăng nhập đầu, trước đó mọi API khác trả 403.
- **Admin chỉ quản trị** (tài khoản, dự án). Với yêu cầu, Test Case, Test Run và Bug, Admin chỉ được xem. Việc chuyên môn do PM, Tester, Developer của dự án làm.
- Bảng quyền đầy đủ và các hàm kiểm tra quyền phải dùng: [docs/phan-quyen.md](docs/phan-quyen.md).

## Quy ước

- **Thay đổi DB**: tạo file migration mới `backend/src/main/resources/db/migration/V<n>__mo_ta.sql`. Không sửa migration đã merge. Hibernate chạy ở chế độ `validate`, không tự sinh bảng.
- **DTO/enum dùng chung**: đặt trong `common/`. Backend và desktop cùng dùng, nên khi đổi một DTO thì cả hai bên đều báo lỗi biên dịch nếu lệch.
- **URL REST**: khai báo trong `common/api/ApiPaths`. Không viết cứng chuỗi URL ở desktop.
- **Đổi nhà cung cấp AI** (NFR06): đặt `AI_PROVIDER=gemini|openai`. Muốn thêm provider mới thì tạo class implements `AiProvider` trong `backend/.../ai/provider/`.
- **API key AI** (NFR03) chỉ nằm ở backend (biến môi trường). Desktop không bao giờ giữ key.
- **Test Case do AI sinh** (NFR08) chỉ là bản nháp `PENDING`. Chỉ được lưu vào dự án sau khi Tester hoặc PM duyệt (`/ai/approve`).
- **Phân quyền**: dùng `ProjectAccess` / `TestCaseService.checkEdit` theo [docs/phan-quyen.md](docs/phan-quyen.md), không tự viết lại.
- **Git**: nhánh `main` (ổn định) ← `develop` ← `feature/<tv>-<ten-chuc-nang>`. Mọi thay đổi đi qua PR, CI phải xanh.
  
