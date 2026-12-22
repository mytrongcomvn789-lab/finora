import { z } from "zod";
import { vi } from "@/messages/vi";

const MAX_PASSWORD_BYTES = 72;
const text = vi.auth.validation;

// Giống quy tắc của backend (API_SPECIFICATION.md §3.2); backend vẫn kiểm tra lại.
const email = z.string().trim().min(1, text.emailRequired).max(254, text.emailInvalid).regex(/^[\x21-\x7E]+@[^@.\s]+(\.[^@.\s]+)+$/, text.emailInvalid);
export const fullName = z.string().trim().min(1, text.fullNameRequired).max(100, text.fullNameTooLong);
export const newPassword = z
  .string()
  .refine((value) => [...value].length >= 8, text.passwordTooShort)
  .refine((value) => new TextEncoder().encode(value).length <= MAX_PASSWORD_BYTES, text.passwordTooLong);
export const confirmPassword = z.string().min(1, text.confirmRequired);
export const mismatch = {
  path: ["confirmPassword"],
  message: text.confirmMismatch,
  // Báo lỗi này cùng lúc với lỗi các ô khác
  when: ({ value }: { value: unknown }) => !!(value as { confirmPassword?: string }).confirmPassword,
};

export const registerSchema = z
  .object({
    fullName,
    email,
    password: newPassword,
    confirmPassword,
  })
  .refine((values) => values.password === values.confirmPassword, mismatch);

export const forgotPasswordSchema = z.object({ email });

export const resetPasswordSchema = z
  .object({ newPassword, confirmPassword })
  .refine((values) => values.newPassword === values.confirmPassword, mismatch);

export const loginSchema = z.object({
  email: z.string().trim().min(1, text.emailRequired),
  password: z.string().min(1, text.passwordRequired),
});

export type RegisterValues = z.infer<typeof registerSchema>;
export type ForgotPasswordValues = z.infer<typeof forgotPasswordSchema>;
export type ResetPasswordValues = z.infer<typeof resetPasswordSchema>;
export type LoginValues = z.infer<typeof loginSchema>;
