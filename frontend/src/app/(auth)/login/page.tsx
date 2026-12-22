import type { Metadata } from "next";
import { AuthWireframe } from "@/components/wireframe/auth-wireframe";

export const metadata: Metadata = { title: "Đăng nhập" };

export default function LoginPage() {
  return (
    <AuthWireframe
      title="Đăng nhập"
      blocks={["Email", "Mật khẩu (hiện/ẩn)", "Nút Đăng nhập"]}
      links={[{ label: "Quên mật khẩu?", href: "/forgot-password" }, { label: "Tạo tài khoản", href: "/register" }]}
    />
  );
}
