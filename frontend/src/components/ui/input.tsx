import { cn } from "@/lib/utils";

/** Chữ 16px trên điện thoại để iOS không tự phóng to khi chạm vào ô. */
export function Input({ className, ...props }: React.ComponentProps<"input">) {
  return (
    <input
      className={cn(
        "h-10 w-full rounded-lg border border-input bg-card px-3 text-base text-foreground transition-colors duration-150 md:text-sm",
        "placeholder:text-subtle aria-invalid:border-expense disabled:opacity-50",
        className,
      )}
      {...props}
    />
  );
}
