"use client";

import { useId } from "react";
import { CategoryIcon } from "@/components/categories/category-icon";
import type { Category } from "@/features/categories/types";
import { vi } from "@/messages/vi";

type CategorySelectProps = {
  label: string;
  /** Đã lọc theo loại thu hoặc chi. */
  categories: Category[];
  value: string;
  onChange: (id: string) => void;
  error?: string;
  /** Nhận focus khi ô này có lỗi. */
  ref?: React.Ref<HTMLInputElement>;
};

/** Lưới danh mục; mỗi ô là radio thật nên dùng được phím mũi tên. */
export function CategorySelect({ label, categories, value, onChange, error, ref }: CategorySelectProps) {
  const id = useId();
  const shown = categories.filter((category) => category.status === "ACTIVE" || String(category.id) === value);
  return (
    <fieldset aria-describedby={error ? `${id}-error` : undefined}>
      <legend className="mb-1.5 text-sm font-medium">{label}</legend>
      <div className="grid grid-cols-[repeat(auto-fill,minmax(5.25rem,1fr))] gap-1">
        {shown.map((category, index) => (
          <label
            key={category.id}
            className="flex cursor-pointer flex-col items-center gap-1.5 rounded-xl border border-transparent px-1 py-2 text-center text-xs transition-colors duration-150 hover:bg-surface has-checked:border-accent has-checked:bg-accent-soft has-focus-visible:outline-2 has-focus-visible:outline-ring"
          >
            <input ref={index === 0 ? ref : undefined} type="radio" name={id} checked={String(category.id) === value} onChange={() => onChange(String(category.id))} className="sr-only" />
            <CategoryIcon icon={category.icon} color={category.color} />
            <span className="line-clamp-2 w-full wrap-break-word">{category.status === "ACTIVE" ? category.name : vi.transactions.archivedOption(category.name)}</span>
          </label>
        ))}
      </div>
      {error && <p id={`${id}-error`} className="mt-1.5 text-sm text-expense">{error}</p>}
    </fieldset>
  );
}
