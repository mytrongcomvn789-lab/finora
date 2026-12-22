import { z } from "zod";
import { confirmPassword, fullName, mismatch, newPassword } from "@/features/auth/schemas";
import { vi } from "@/messages/vi";

export const profileSchema = z.object({ fullName });

export const changePasswordSchema = z
  .object({ currentPassword: z.string().min(1, vi.profile.currentPasswordRequired), newPassword, confirmPassword })
  .refine((values) => values.newPassword === values.confirmPassword, mismatch)
  .refine((values) => values.newPassword !== values.currentPassword, { path: ["newPassword"], message: vi.profile.passwordUnchanged });

export type ProfileValues = z.infer<typeof profileSchema>;
export type ChangePasswordValues = z.infer<typeof changePasswordSchema>;
