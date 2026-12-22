import { cn } from "@/lib/utils";

/** Khung popover nằm dưới nút mở nó, thẳng mép trái (`start`) hoặc phải (`end`). Trình duyệt chưa định vị được thì hiện giữa màn hình. */
export const popoverClass = (align: "start" | "end", className?: string) =>
  cn(
    "m-auto rounded-xl border bg-card text-foreground shadow-popover",
    "supports-[position-area:bottom]:inset-auto supports-[position-area:bottom]:m-0 supports-[position-area:bottom]:[position-try-fallbacks:flip-block,flip-inline]",
    align === "end"
      ? "supports-[position-area:bottom]:[position-area:bottom_span-left]"
      : "supports-[position-area:bottom]:[position-area:bottom_span-right]",
    className,
  );
