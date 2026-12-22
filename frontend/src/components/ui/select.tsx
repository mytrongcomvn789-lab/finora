import { ChevronDown } from "lucide-react";
import { cn } from "@/lib/utils";

/** `<select>` của trình duyệt: trên điện thoại mở bộ chọn quen thuộc của máy. */
export function Select({ className, ...props }: React.ComponentProps<"select">) {
  return (
    <div className="relative">
      <select
        className={cn(
          "h-10 w-full appearance-none rounded-lg border border-input bg-card pr-9 pl-3 text-base text-foreground transition-colors duration-150 md:text-sm",
          "aria-invalid:border-expense disabled:opacity-50",
          className,
        )}
        {...props}
      />
      <ChevronDown aria-hidden size={16} strokeWidth={1.5} className="pointer-events-none absolute top-3 right-3 text-muted-foreground" />
    </div>
  );
}
