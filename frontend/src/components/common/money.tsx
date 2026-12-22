"use client";

import type { LucideIcon } from "lucide-react";
import { useFormats } from "@/features/settings/formats";
import { formatMoney, type FormatMoneyOptions } from "@/lib/money";
import { cn } from "@/lib/utils";

type MoneyProps = { value: string; sign?: FormatMoneyOptions["sign"]; icon?: LucideIcon; className?: string };

/** Số tiền theo định dạng người dùng chọn. */
export function Money({ value, sign, icon: Icon, className }: MoneyProps) {
  const { numberFormat } = useFormats();
  return (
    <span className={cn("inline-flex items-center gap-1 whitespace-nowrap tabular-nums", className)}>
      {Icon && <Icon aria-hidden size={16} strokeWidth={1.5} className="shrink-0" />}
      {formatMoney(value, { format: numberFormat, sign })}
    </span>
  );
}
