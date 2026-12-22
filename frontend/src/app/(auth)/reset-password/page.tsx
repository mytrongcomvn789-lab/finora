import type { Metadata } from "next";
import { ResetPasswordForm } from "@/components/auth/reset-password-form";
import { vi } from "@/messages/vi";

// Địa chỉ trang chứa token, không gửi nó sang trang khác qua header Referer
export const metadata: Metadata = { title: vi.auth.resetTitle, referrer: "no-referrer" };

export default async function ResetPasswordPage({ searchParams }: PageProps<"/reset-password">) {
  const { token } = await searchParams;
  return (
    <>
      <h1 className="mb-6 text-2xl font-semibold tracking-tight">{vi.auth.resetTitle}</h1>
      <ResetPasswordForm token={typeof token === "string" ? token : ""} />
    </>
  );
}
