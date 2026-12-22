# Prompt 01: Khởi tạo kiến trúc Finora

> Cách dùng: gửi nguyên phần bên dưới đường kẻ cho Claude Code. Prompt có 2 bước; Claude phải dừng sau bước 1 để bạn duyệt.

---

# NHIỆM VỤ: KHỞI TẠO KIẾN TRÚC DỰ ÁN FINORA

Bạn đóng vai Senior Software Architect kiêm Full-stack Engineer cho **Finora**, nền tảng quản lý tài chính cá nhân.

## Nguồn thông tin (đọc kỹ trước khi làm)

- `docs/PRD.md`: yêu cầu sản phẩm. **Phụ lục A** là các quyết định thiết kế đã được chốt, không cần hỏi lại.
- `CLAUDE.md` và các file trong `.claude/rules/`: stack, cấu trúc thư mục, quy tắc nghiệp vụ, bảo mật, quy ước code, design system.

Nếu hai nguồn mâu thuẫn nhau, hãy nêu ra, không tự chọn.

## Phạm vi của nhiệm vụ này

- **Chỉ viết tài liệu.** Không tạo code ứng dụng, không khởi tạo project Spring Boot hay Next.js, không tạo migration.
- Mọi tài liệu viết bằng **tiếng Việt**; định danh kỹ thuật giữ tiếng Anh.
- Không triển khai tính năng AI.
- Không tự đặt ra quy tắc nghiệp vụ quan trọng. Chỗ nào PRD chưa rõ thì đề xuất phương án mặc định và đánh dấu "chờ duyệt".

---

## BƯỚC 1: PHÂN TÍCH (xong thì DỪNG, chờ tôi duyệt)

Trả lời trực tiếp trong chat, ngắn gọn, dạng danh sách:

1. **Tóm tắt hiểu biết**: các module, phụ thuộc giữa các module, thực thể chính và quan hệ.
2. **Kiểm tra nhất quán**: chỗ nào trong PRD tự mâu thuẫn, hoặc mâu thuẫn với `CLAUDE.md`/`.claude/rules/`, hoặc mâu thuẫn với Phụ lục A.
3. **Vấn đề còn mở**: những điểm PRD và Phụ lục A chưa trả lời mà ảnh hưởng tới thiết kế. Mỗi điểm gồm: câu hỏi, các phương án, phương án đề xuất, lý do.
4. **Rủi ro kỹ thuật** và cách giảm thiểu.
5. **Dàn ý** của 5 tài liệu sẽ viết ở bước 2 (chỉ tiêu đề các mục).

Sau đó dừng và chờ tôi trả lời. Không viết file nào ở bước này.

---

## BƯỚC 2: VIẾT TÀI LIỆU (chỉ làm khi tôi đã duyệt bước 1)

Tạo 5 file sau, nhất quán với nhau và với PRD (cùng tên bảng, tên cột, enum, endpoint, kiểu dữ liệu):

### `docs/ARCHITECTURE.md`
- Sơ đồ tổng thể (Mermaid): trình duyệt → Next.js (rewrite `/api`) → Spring Boot → PostgreSQL; các dịch vụ ngoài SMTP và R2.
- Cấu trúc thư mục chi tiết của `frontend/` và `backend/` (backend theo module nghiệp vụ, mỗi module có controller/service/repository/entity/dto).
- Luồng xác thực bằng session + CSRF, cùng domain qua rewrite.
- Thiết kế sổ cái: luồng tạo, sửa, xoá, hoàn tác giao dịch; thứ tự khoá ví; ranh giới transaction.
- Bộ lập lịch giao dịch định kỳ: chu kỳ chạy, chống trùng, xử lý bù kỳ bị lỡ, chế độ AUTO/CONFIRM.
- Thông báo dùng `@TransactionalEventListener(AFTER_COMMIT)`.
- Xử lý lỗi tập trung (`ProblemDetail`), logging, cấu hình theo môi trường, quản lý secrets.
- Chiến lược kiểm thử:
  - Backend: JUnit + Mockito cho unit test; Testcontainers PostgreSQL cho integration test.
  - Frontend: Vitest + Testing Library + Playwright.
  - Danh sách các kịch bản bắt buộc phải test, lấy từ §27 của PRD.

### `docs/DATABASE.md`
- ERD bằng Mermaid cho toàn bộ bảng trong PRD §21.
- Mỗi bảng: cột, kiểu dữ liệu, null/not null, mặc định, khoá, ràng buộc `CHECK`, unique, index, quy tắc `ON DELETE`.
- Tiền dùng `NUMERIC(19,2)`; thời điểm `TIMESTAMPTZ`; ngày giao dịch `DATE`.
- Ràng buộc đảm bảo cô lập dữ liệu và tính hợp lệ theo loại giao dịch (ví dụ `TRANSFER` phải có ví đích và không có danh mục).
- Các truy vấn quan trọng (số dư, tổng thu chi theo kỳ, mức dùng ngân sách) và index phục vụ chúng.
- Kế hoạch migration Flyway (danh sách file V1, V2… và nội dung từng file), dữ liệu seed danh mục mặc định.

### `docs/API_SPECIFICATION.md`
- Quy ước chung:
  - Endpoint gốc `/api/v1`.
  - Phân trang, lọc, sắp xếp.
  - Định dạng tiền (chuỗi), định dạng ngày.
  - Mẫu lỗi `ProblemDetail` + bảng mã lỗi nghiệp vụ.
  - CSRF, `clientRequestId`.
- Với từng endpoint trong PRD §25:
  - Mô tả.
  - Request (DTO + quy tắc validate).
  - Response (DTO + ví dụ JSON).
  - Mã lỗi.
  - Quy tắc phân quyền.

### `docs/UI_GUIDELINES.md`
- Lấy design system từ `.claude/rules/design-system.md` làm nền và mở rộng: design token cho chế độ sáng và tối, typography, khoảng cách, component, biểu đồ, trạng thái (loading/empty/error/success), responsive, khả năng tiếp cận.
- Danh sách màn hình (PRD §23), mỗi màn hình mô tả bố cục và các thành phần chính.
- Danh sách component dùng chung cần xây dựng.

### `docs/DEVELOPMENT_ROADMAP.md`
- Chia theo giai đoạn của PRD §26, **không có hạn chót**.
- Mỗi giai đoạn gồm:
  - Mục tiêu.
  - Danh sách việc nhỏ (mỗi việc làm xong trong một phiên).
  - Phụ thuộc.
  - Tiêu chí hoàn thành (theo Định nghĩa hoàn thành ở Phần XI của PRD).
  - Các test bắt buộc.
- Đánh dấu rõ việc nào phải làm trước, việc nào làm song song được.

Sau khi viết xong:
- Rút gọn `.claude/rules/design-system.md` thành các quy tắc bắt buộc ngắn gọn, kèm tham chiếu tới `docs/UI_GUIDELINES.md` cho phần chi tiết.
- Liệt kê những giả định bạn đã đưa vào tài liệu mà chưa được tôi duyệt.
- Dừng lại, chờ tôi duyệt trước khi bắt đầu viết code.
