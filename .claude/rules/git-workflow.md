# Quy trình Git

- **Không commit hay push thẳng lên `main`.** Mỗi phần việc làm trên một nhánh riêng: `feature/<tên>`, `fix/<tên>`, `chore/<tên>`, `docs/<tên>`.
- Commit hoặc push chỉ khi được yêu cầu. Push nhánh rồi mở pull request vào `main`; mô tả ghi đã làm gì và đã kiểm tra thế nào.
- Chỉ merge khi GitHub Actions (`.github/workflows/ci.yml`: `backend`, `frontend`, `e2e`) đạt và người dùng đã đồng ý. Claude không tự merge.
- Merge kiểu **squash**, xoá nhánh sau khi merge, rồi cập nhật `main` ở máy trước khi tạo nhánh mới.
- Không force-push lên `main`.
