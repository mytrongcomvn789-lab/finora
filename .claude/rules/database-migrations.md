---
paths:
  - "backend/src/main/resources/db/migration/**"
  - "backend/**/entity/**"
---

# Database và migration

- Thay đổi schema **chỉ qua migration Flyway mới**; không sửa migration đã merge.
- Tên file theo dạng `V1__init.sql`, `V2__...`.
- Kiểu dữ liệu: tiền `NUMERIC(19,2)`, thời điểm `TIMESTAMPTZ`, ngày giao dịch `DATE` (chi tiết ở `business-rules.md`).
