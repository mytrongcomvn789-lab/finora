import { cn } from "@/lib/utils";

/** Chữ cái đầu của tên. Luôn đứng cạnh tên đầy đủ nên ẩn với trình đọc màn hình. */
export function Avatar({ initials, className }: { initials: string | undefined; className?: string }) {
  return (
    <span
      aria-hidden
      className={cn("flex size-9 shrink-0 items-center justify-center rounded-full bg-accent-soft text-sm font-medium text-accent-text", className)}
    >
      {initials}
    </span>
  );
}
