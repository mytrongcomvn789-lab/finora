"use client";

import { ChevronDown } from "lucide-react";
import { useId, useRef, useState } from "react";
import { FormField } from "@/components/common/form-field";
import { MoneyInput } from "@/components/common/money-input";
import { Button, buttonVariants } from "@/components/ui/button";
import { popoverClass } from "@/components/ui/popover";
import { useFormats } from "@/features/settings/formats";
import type { TransactionFilters } from "@/features/transactions/types";
import { formatMoney } from "@/lib/money";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

const text = vi.transactions;
type AmountRange = Pick<TransactionFilters, "minAmount" | "maxAmount">;

export function AmountFilter({ value, onChange }: { value: AmountRange; onChange: (range: AmountRange) => void }) {
  const id = useId();
  const popover = useRef<HTMLDivElement>(null);
  const { numberFormat } = useFormats();
  const [min, setMin] = useState("");
  const [max, setMax] = useState("");
  const invalid = min !== "" && max !== "" && BigInt(min) > BigInt(max);
  const money = (amount: string) => formatMoney(amount, { format: numberFormat });
  const label = value.minAmount && value.maxAmount ? `${money(value.minAmount)} – ${money(value.maxAmount)}`
    : value.minAmount ? `${text.minAmount} ${money(value.minAmount)}`
    : value.maxAmount ? `${text.maxAmount} ${money(value.maxAmount)}`
    : text.moreFilters;

  return (
    <>
      <button
        type="button"
        popoverTarget={id}
        aria-label={label === text.moreFilters ? label : `${text.moreFilters}: ${label}`}
        className={cn(buttonVariants({ variant: "secondary" }), "w-full justify-between px-3 font-normal max-md:h-11 max-md:text-base")}
      >
        <span className="truncate">{label}</span>
        <ChevronDown aria-hidden size={16} strokeWidth={1.5} className="shrink-0 text-muted-foreground" />
      </button>
      <div
        ref={popover}
        id={id}
        popover="auto"
        role="dialog"
        aria-label={text.moreFilters}
        // Không dùng onToggle: sự kiện đó đến sau khi đã mở, gõ nhanh sẽ bị xoá mất số vừa nhập
        onBeforeToggle={(event) => {
          if (event.newState !== "open") return;
          setMin(value.minAmount ?? "");
          setMax(value.maxAmount ?? "");
        }}
        className={popoverClass("end", "w-72 p-4")}
      >
        <form
          onSubmit={(event) => {
            event.preventDefault();
            if (invalid) return;
            popover.current?.hidePopover();
            onChange({ minAmount: min || undefined, maxAmount: max || undefined });
          }}
          className="flex flex-col gap-3"
        >
          <FormField label={text.minAmount}>{(control) => <MoneyInput {...control} value={min} onChange={setMin} />}</FormField>
          <FormField label={text.maxAmount} error={invalid ? text.amountRangeInvalid : undefined}>
            {(control) => <MoneyInput {...control} value={max} onChange={setMax} />}
          </FormField>
          <Button type="submit" className="max-md:h-11">{text.apply}</Button>
        </form>
      </div>
    </>
  );
}
