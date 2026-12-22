---
paths:
  - "backend/**"
---

# Quy ước backend

- Tầng rõ ràng: Controller (HTTP, validate) → Service (nghiệp vụ, transaction) → Repository → Entity. Controller không gọi repository trực tiếp.
- Không trả entity ra API; dùng DTO (Java `record`). Mapping viết tay hoặc MapStruct.
- Validate input bằng Bean Validation (`@Valid`) và kiểm tra nghiệp vụ trong service.
- Xử lý lỗi tập trung bằng `@RestControllerAdvice`, trả `ProblemDetail` (RFC 9457) kèm mã lỗi nghiệp vụ và thông báo tiếng Việt.
- API dưới `/api/v1`, danh sách phân trang `page`/`size`/`sort`.
