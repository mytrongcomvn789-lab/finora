import type { FieldValues, Path, UseFormReturn } from "react-hook-form";
import { vi } from "@/messages/vi";
import { ApiError } from "./api-client";

/** Đưa lỗi từ backend vào form: lỗi của ô nào hiện dưới ô đó, còn lại hiện ở đầu form. */
export function showApiError<T extends FieldValues>(
  form: UseFormReturn<T>,
  error: unknown,
  /** Lỗi nghiệp vụ thuộc về một ô, ví dụ email đã được đăng ký. */
  fieldOfCode: Partial<Record<string, Path<T>>> = {},
) {
  if (!(error instanceof ApiError)) {
    form.setError("root", { message: vi.errors.unexpected });
    return;
  }
  const field = fieldOfCode[error.code];
  if (field) {
    form.setError(field, { message: error.message }, { shouldFocus: true });
    return;
  }
  const known = error.errors.filter((problem) => problem.field !== null && problem.field in form.getValues());
  known.forEach((problem, index) =>
    form.setError(problem.field as Path<T>, { message: problem.message }, { shouldFocus: index === 0 }));
  if (known.length === 0 || known.length < error.errors.length) form.setError("root", { message: error.message });
}
