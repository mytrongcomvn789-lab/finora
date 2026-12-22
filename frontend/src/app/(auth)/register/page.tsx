import type { Metadata } from "next";
import { AuthWireframe } from "@/components/wireframe/auth-wireframe";

export const metadata: Metadata = { title: "Tạo tài khoản" };

export default function RegisterPage() {
  return (
    <AuthWireframe
      title="Tạo tài khoản"
      blocks={["Họ tên", "Email", "Mật khẩu (tối thiểu 8 ký tự)", "Xác nhận mật khẩu", "Nút Tạo tài khoản"]}
      links={[{ label: "Đăng nhập", href: "/login" }]}
    />
  );
}
