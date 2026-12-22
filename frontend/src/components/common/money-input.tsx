"use client";

import { useLayoutEffect, useReducer, useRef } from "react";
import { toast } from "sonner";
import { Input } from "@/components/ui/input";
import { Button } from "@/components/ui/button";
import { useFormats } from "@/features/settings/formats";
import { caretAfterDigits, cleanMoneyDraft, formatMoneyDraft, parseMoneyInput } from "@/lib/money";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

type MoneyInputProps = Omit<React.ComponentProps<"input">, "value" | "onChange" | "type"> & {
  /** Chuỗi chữ số, ví dụ `"1250000"`; rỗng khi chưa nhập. */
  value: string;
  onChange: (value: string) => void;
  /** Hiện nút đổi dấu, vì bàn phím số trên điện thoại không có dấu trừ. */
  allowNegative?: boolean;
};

export function MoneyInput({ value, onChange, allowNegative = false, className, ...props }: MoneyInputProps) {
  const { numberFormat } = useFormats();
  const caret = useRef<{ input: HTMLInputElement; digits: number } | null>(null);
  const [, rerender] = useReducer((count: number) => count + 1, 0);
  const shown = formatMoneyDraft(value, numberFormat);

  // Dấu nhóm nghìn thêm bớt khi gõ làm con trỏ nhảy về cuối, nên đặt lại theo số chữ số đứng trước nó
  useLayoutEffect(() => {
    if (!caret.current) return;
    const { input, digits } = caret.current;
    caret.current = null;
    const position = caretAfterDigits(shown, digits);
    input.setSelectionRange(position, position);
  });

  return (
    <div className="flex gap-2">
      {allowNegative && (
        <Button
          variant="secondary"
          aria-label={vi.money.negative}
          aria-pressed={value.startsWith("-")}
          onClick={() => onChange(value.startsWith("-") ? value.slice(1) : `-${value}`)}
          className="w-11 shrink-0 px-0 text-base max-md:h-11"
        >
          <span aria-hidden>±</span>
        </Button>
      )}
      <div className="relative flex-1">
        <Input
          inputMode="numeric"
          autoComplete="off"
          {...props}
          value={shown}
          onChange={({ currentTarget: input }) => {
            const before = input.value.slice(0, input.selectionStart ?? input.value.length);
            caret.current = { input, digits: before.replace(/\D/g, "").length };
            const next = cleanMoneyDraft(input.value, allowNegative);
            if (next !== null) onChange(next);
            // Giá trị không đổi (gõ chữ) thì vẫn phải render lại để đặt con trỏ
            rerender();
          }}
          onPaste={(event) => {
            event.preventDefault();
            const pasted = parseMoneyInput(event.clipboardData.getData("text"));
            if (pasted === null || (pasted.startsWith("-") && !allowNegative)) toast.error(vi.money.pasteInvalid, { id: "money-paste" });
            else onChange(pasted);
          }}
          className={cn("pr-8 tabular-nums max-md:h-11", className)}
        />
        <span aria-hidden className="pointer-events-none absolute inset-y-0 right-3 flex items-center text-sm text-muted-foreground">₫</span>
      </div>
    </div>
  );
}
