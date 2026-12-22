import type { Metadata } from "next";
import { AuthWireframe } from "@/components/wireframe/auth-wireframe";

export const metadata: Metadata = { title: "Quên mật khẩu" };

export default function ForgotPasswordPage() {
  return (
    <AuthWireframe
      title="Quên mật khẩu"
      blocks={["Email", "Nút Gửi liên kết"]}
      links={[{ label: "Đăng nhập", href: "/login" }]}
    />
  );
}
