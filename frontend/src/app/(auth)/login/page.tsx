import type { Metadata } from "next";
import { AuthLink } from "@/components/auth/auth-link";
import { LoginForm } from "@/components/auth/login-form";
import { FormNotice } from "@/components/common/form-field";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.auth.login };

export default async function LoginPage({ searchParams }: PageProps<"/login">) {
  const { reset } = await searchParams;
  return (
    <>
      <h1 className="mb-6 text-2xl font-semibold tracking-tight">{vi.auth.login}</h1>
      {reset === "done" && <div className="mb-4"><FormNotice>{vi.auth.resetDone}</FormNotice></div>}
      <LoginForm />
      <div className="mt-2 flex flex-wrap justify-between gap-x-4 text-sm">
        <AuthLink href="/forgot-password">{vi.auth.forgotPassword}</AuthLink>
        <AuthLink href="/register">{vi.auth.register}</AuthLink>
      </div>
    </>
  );
}
