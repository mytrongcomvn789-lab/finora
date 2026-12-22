import type { Metadata } from "next";
import { AuthWireframe } from "@/components/wireframe/auth-wireframe";

export const metadata: Metadata = { title: "Đặt lại mật khẩu" };

export default function ResetPasswordPage() {
  return (
    <AuthWireframe
      title="Đặt lại mật khẩu"
      blocks={["Mật khẩu mới", "Xác nhận mật khẩu", "Nút Lưu mật khẩu"]}
      links={[{ label: "Gửi lại liên kết", href: "/forgot-password" }]}
    />
  );
}
