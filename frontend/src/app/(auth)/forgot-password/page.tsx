import type { Metadata } from "next";
import { AuthLink } from "@/components/auth/auth-link";
import { ForgotPasswordForm } from "@/components/auth/forgot-password-form";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.auth.forgotTitle };

export default function ForgotPasswordPage() {
  return (
    <>
      <h1 className="mb-4 text-2xl font-semibold tracking-tight">{vi.auth.forgotTitle}</h1>
      <ForgotPasswordForm />
      <div className="mt-2 text-sm"><AuthLink href="/login">{vi.auth.backToLogin}</AuthLink></div>
    </>
  );
}
