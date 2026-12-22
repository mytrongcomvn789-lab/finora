import { z } from "zod";
import { vi } from "@/messages/vi";

const MAX_PASSWORD_BYTES = 72;
const text = vi.auth.validation;

/** Giống quy tắc của backend (API_SPECIFICATION.md §3.2); backend vẫn kiểm tra lại. */
export const registerSchema = z
  .object({
    fullName: z.string().trim().min(1, text.fullNameRequired).max(100, text.fullNameTooLong),
    email: z.string().trim().min(1, text.emailRequired).max(254, text.emailInvalid).regex(/^[\x21-\x7E]+@[^@.\s]+(\.[^@.\s]+)+$/, text.emailInvalid),
    password: z
      .string()
      .refine((value) => [...value].length >= 8, text.passwordTooShort)
      .refine((value) => new TextEncoder().encode(value).length <= MAX_PASSWORD_BYTES, text.passwordTooLong),
    confirmPassword: z.string().min(1, text.confirmRequired),
  })
  .refine((values) => values.password === values.confirmPassword, {
    path: ["confirmPassword"],
    message: text.confirmMismatch,
    // Báo lỗi này cùng lúc với lỗi các ô khác
    when: ({ value }) => !!(value as { confirmPassword?: string }).confirmPassword,
  });

export const loginSchema = z.object({
  email: z.string().trim().min(1, text.emailRequired),
  password: z.string().min(1, text.passwordRequired),
});

export type RegisterValues = z.infer<typeof registerSchema>;
export type LoginValues = z.infer<typeof loginSchema>;
