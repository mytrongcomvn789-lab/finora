import { cn } from "@/lib/utils";
import { CATEGORY_ICONS } from "./icon-options";

/** Icon tròn theo màu của danh mục. Luôn đứng cạnh tên nên ẩn với trình đọc màn hình. */
export function CategoryIcon({ icon, color, className }: { icon: string; color: string; className?: string }) {
  const Icon = (CATEGORY_ICONS[icon] ?? CATEGORY_ICONS["circle-ellipsis"]).icon;
  return (
    <span
      aria-hidden
      style={{ color, backgroundColor: `color-mix(in srgb, ${color} 15%, transparent)` }}
      className={cn("flex size-9 shrink-0 items-center justify-center rounded-full", className)}
    >
      <Icon size={20} strokeWidth={1.5} />
    </span>
  );
}
