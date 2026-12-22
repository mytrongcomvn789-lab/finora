import { cn } from "@/lib/utils";

/** Công tắc bật/tắt. Vẫn là checkbox nên dùng được bằng phím Space và với `<label>`. */
export function Switch({ className, ...props }: Omit<React.ComponentProps<"input">, "type" | "role">) {
  return (
    <input
      type="checkbox"
      role="switch"
      className={cn(
        "relative h-6 w-11 shrink-0 cursor-pointer appearance-none rounded-full bg-subtle transition-colors duration-150",
        "before:absolute before:top-0.5 before:left-0.5 before:size-5 before:rounded-full before:bg-white before:transition-transform before:duration-150",
        "checked:bg-accent-solid checked:before:translate-x-5 disabled:cursor-not-allowed disabled:opacity-50",
        className,
      )}
      {...props}
    />
  );
}
