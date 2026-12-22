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
