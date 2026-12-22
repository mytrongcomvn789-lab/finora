import type { LucideIcon } from "lucide-react";
import { useId } from "react";
import { cn } from "@/lib/utils";

type SegmentedControlProps<T extends string> = {
  label: string;
  options: readonly { value: T; label: string; icon?: LucideIcon }[];
  value: T | undefined;
  onChange: (value: T) => void;
};

/** Chọn một trong vài lựa chọn ngắn. */
export function SegmentedControl<T extends string>({ label, options, value, onChange }: SegmentedControlProps<T>) {
  const name = useId();
  return (
    <fieldset className="inline-flex rounded-full border bg-card p-1">
      <legend className="sr-only">{label}</legend>
      {options.map(({ value: option, label: text, icon: Icon }) => (
        <label
          key={option}
          className={cn(
            "flex h-11 cursor-pointer items-center gap-2 rounded-full px-3 text-sm whitespace-nowrap text-muted-foreground transition-colors duration-150",
            "hover:text-foreground has-checked:bg-accent-soft has-checked:text-accent-text",
            "has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-ring",
          )}
        >
          <input
            type="radio"
            name={name}
            value={option}
            checked={option === value}
            onChange={() => onChange(option)}
            className="sr-only"
          />
          {Icon && <Icon aria-hidden size={16} strokeWidth={1.5} className="max-sm:hidden" />}
          {text}
        </label>
      ))}
    </fieldset>
  );
}
