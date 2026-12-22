import { cn } from "@/lib/utils";

export function Textarea({ className, ...props }: React.ComponentProps<"textarea">) {
  return (
    <textarea
      rows={2}
      className={cn(
        "w-full rounded-lg border border-input bg-card px-3 py-2 text-base text-foreground transition-colors duration-150 md:text-sm",
        "placeholder:text-subtle aria-invalid:border-expense disabled:opacity-50",
        className,
      )}
      {...props}
    />
  );
}
