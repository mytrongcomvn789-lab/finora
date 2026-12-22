"use client";

import { Check } from "lucide-react";
import { useId } from "react";
import { cn } from "@/lib/utils";
import { CATEGORY_COLORS, CATEGORY_ICONS } from "./icon-options";

type PickerProps = { label: string; value: string; onChange: (value: string) => void };

// Ô chọn là radio thật nên dùng được phím mũi tên
const OPTION = "flex size-11 cursor-pointer items-center justify-center has-focus-visible:outline-2 has-focus-visible:-outline-offset-2 has-focus-visible:outline-ring";

export function IconPicker({ label, value, onChange }: PickerProps) {
  const name = useId();
  return (
    <fieldset>
      <legend className="mb-1.5 text-sm font-medium">{label}</legend>
      <div className="grid max-h-45 grid-cols-[repeat(auto-fill,2.75rem)] justify-between overflow-y-auto rounded-lg border border-input p-1">
        {Object.entries(CATEGORY_ICONS).map(([option, { icon: Icon, label: text }]) => (
          <label
            key={option}
            title={text}
            className={cn(OPTION, "rounded-lg text-muted-foreground transition-colors duration-150 hover:bg-surface has-checked:bg-accent-soft has-checked:text-accent-text")}
          >
            <input type="radio" name={name} aria-label={text} checked={option === value} onChange={() => onChange(option)} className="sr-only" />
            <Icon aria-hidden size={20} strokeWidth={1.5} />
          </label>
        ))}
      </div>
    </fieldset>
  );
}

export function ColorPicker({ label, value, onChange }: PickerProps) {
  const name = useId();
  // Màu ngoài bảng (tạo qua API) vẫn hiện để không bị đổi khi người dùng chỉ sửa tên
  const colors = CATEGORY_COLORS.some((color) => color.value === value) ? CATEGORY_COLORS : [...CATEGORY_COLORS, { value, label: value }];
  return (
    <fieldset>
      <legend className="mb-1.5 text-sm font-medium">{label}</legend>
      <div className="flex flex-wrap">
        {colors.map((color) => (
          <label key={color.value} title={color.label} className={cn(OPTION, "rounded-full")}>
            <input type="radio" name={name} aria-label={color.label} checked={color.value === value} onChange={() => onChange(color.value)} className="sr-only" />
            <span
              aria-hidden
              style={{ backgroundColor: color.value }}
              className={cn("flex size-8 items-center justify-center rounded-full text-white", color.value === value && "ring-2 ring-foreground ring-offset-2 ring-offset-card")}
            >
              {color.value === value && <Check size={16} strokeWidth={2.5} />}
            </span>
          </label>
        ))}
      </div>
    </fieldset>
  );
}
