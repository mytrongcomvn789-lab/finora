import type { Metadata } from "next";
import { AuthLink } from "@/components/auth/auth-link";
import { RegisterForm } from "@/components/auth/register-form";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.auth.register };

export default function RegisterPage() {
  return (
    <>
      <h1 className="mb-6 text-2xl font-semibold tracking-tight">{vi.auth.register}</h1>
      <RegisterForm />
      <p className="mt-2 flex flex-wrap items-center gap-x-1.5 text-sm text-muted-foreground">
        {vi.auth.haveAccount}
        <AuthLink href="/login">{vi.auth.login}</AuthLink>
      </p>
    </>
  );
}
