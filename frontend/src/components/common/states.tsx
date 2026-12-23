import type { LucideIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

/** Khối xám giữ chỗ trong lúc tải; đặt kích thước đúng bằng nội dung thật. */
export function SkeletonBlock({ className }: { className?: string }) {
  return <div aria-hidden className={cn("animate-pulse rounded-2xl bg-border/60", className)} />;
}

export function ErrorState({ message, onRetry }: { message: string; onRetry: () => void }) {
  return (
    <div role="alert" className="flex flex-col items-start gap-3 rounded-2xl border bg-card p-6 text-sm">
      <p>{message}</p>
      <Button variant="secondary" onClick={onRetry}>{vi.common.retry}</Button>
    </div>
  );
}

type EmptyStateProps = { icon: LucideIcon; title: string; description: string; action?: React.ReactNode; /** Không vẽ khung, khi đã nằm trong card. */ bare?: boolean };

export function EmptyState({ icon: Icon, title, description, action, bare = false }: EmptyStateProps) {
  return (
    <div className={cn("flex flex-col items-center gap-2 px-6 py-12 text-center", !bare && "rounded-2xl border bg-card")}>
      <Icon aria-hidden size={40} strokeWidth={1.5} className="text-subtle" />
      <p className="mt-2 font-medium">{title}</p>
      <p className="max-w-sm text-sm text-muted-foreground">{description}</p>
      {action && <div className="mt-3">{action}</div>}
    </div>
  );
}
