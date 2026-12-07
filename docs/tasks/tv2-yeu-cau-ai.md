# TV2 – Quản lý yêu cầu & sinh Test Case bằng AI

**SRS:** 3.3, 3.4, NFR06–NFR08 · **Nhánh:** `feature/tv2` · **Migration:** V20–V29

## Phạm vi được sửa
- Backend: `requirement/` (gồm `parser/`), `ai/` (gồm `provider/`), `resources/prompts/`
- Desktop: `feature/requirement/`, `feature/aigen/`, `api/RequirementApi` (mới), `api/AiApi`
- FXML: `view/requirement/`, `view/aigen/`

## Việc cần làm
### Backend
1. `RequirementService`: gán module, sửa yêu cầu (PUT), lọc theo module.
2. Import tài liệu: sau khi `/extract` trả text, cho phép lưu thành 1 hoặc nhiều yêu cầu
   (endpoint nhận danh sách yêu cầu, gắn `source` + `sourceFile`).
3. Hỗ trợ thêm `.doc` (Word cũ) nếu khả thi bằng POI `HWPFDocument`.
4. AI: thử lại 1 lần khi AI trả JSON hỏng; giới hạn độ dài nội dung yêu cầu gửi đi.
5. Unit test `PromptBuilder` và các parser (dùng file mẫu nhỏ trong `src/test/resources`).

### Desktop
6. Màn hình Yêu cầu: bảng danh sách, thêm/sửa/xóa, lọc module, import file (FileChooser .docx/.pdf/.txt)
   → xem trước text → tách/lưu yêu cầu. Hiển thị số Test Case liên kết.
7. Màn hình Sinh Test Case AI:
   - Thay ô nhập Requirement ID bằng ComboBox yêu cầu của dự án.
   - Cho sửa bản nháp (dialog chi tiết đủ các trường SRS 3.4).
   - Nút "Từ chối" để loại bản nháp; hiển thị đang xử lý khi chờ AI.

## Lưu ý
- Không chạy được AI thật nếu chưa có key → test bằng một `AiProvider` giả (mock) trong test.
- Không để lộ API key trong log.

## Hoàn thành
Theo mục "Hoàn thành khi" trong `CLAUDE.md`.
