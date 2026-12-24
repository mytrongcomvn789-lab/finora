import Link from "next/link";
import { buttonVariants } from "@/components/ui/button";
import { vi } from "@/messages/vi";

type MessagePageProps = { title: string; description: string; action?: React.ReactNode };

/** Trang chỉ có một thông điệp: không tìm thấy trang hoặc trang bị lỗi. */
export function MessagePage({ title, description, action }: MessagePageProps) {
  return (
    <div className="mx-auto flex max-w-md flex-col items-center gap-3 px-4 py-24 text-center">
      <h1 className="text-2xl font-semibold tracking-tight">{title}</h1>
      <p className="text-muted-foreground">{description}</p>
      <div className="mt-3 flex flex-wrap justify-center gap-3 *:h-11">
        {action}
        <Link href="/dashboard" prefetch={false} className={buttonVariants({ variant: action ? "secondary" : "primary" })}>{vi.errors.goHome}</Link>
      </div>
    </div>
  );
}
