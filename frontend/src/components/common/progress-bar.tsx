"use client";

import { TriangleAlert } from "lucide-react";
import { percentLabel } from "@/components/charts/chart-data";
import type { BudgetLevel } from "@/features/budgets/types";
import { useFormats } from "@/features/settings/formats";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

const LEVELS: Record<BudgetLevel, { bar: string; text: string; warning?: string }> = {
  NORMAL: { bar: "bg-accent", text: "text-muted-foreground" },
  NEAR_LIMIT: { bar: "bg-chart-warning", text: "text-warning", warning: vi.budgets.nearLimit },
  EXCEEDED: { bar: "bg-expense", text: "text-expense", warning: vi.budgets.exceeded },
};

type ProgressBarProps = {
  /** Đang đo cái gì, cho trình đọc màn hình. */
  label: string;
  /** Có thể quá 100, ví dụ `"125.50"`. */
  percent: string;
  level?: BudgetLevel;
  /** Câu đọc phần trăm; mặc định là "Đã dùng …" của ngân sách. */
  describe?: (percent: string) => string;
};

/** Thanh tiến độ kèm chữ, để không phải phân biệt mức chỉ bằng màu. */
export function ProgressBar({ label, percent, level = "NORMAL", describe = vi.budgets.used }: ProgressBarProps) {
  const { numberFormat } = useFormats();
  const { bar, text, warning } = LEVELS[level];
  const width = Math.min(Number(percent), 100);
  const used = describe(percentLabel(percent, numberFormat));
  return (
    <div>
      <div
        role="progressbar"
        aria-label={label}
        aria-valuenow={width}
        aria-valuetext={warning ? `${used}, ${warning}` : used}
        className="h-2 overflow-hidden rounded-full bg-border"
      >
        <div className={cn("h-full rounded-full", bar)} style={{ width: `${width}%` }} />
      </div>
      <p aria-hidden className={cn("mt-1.5 flex items-center gap-1 text-xs tabular-nums", text)}>
        {warning && <TriangleAlert size={12} strokeWidth={1.5} className="shrink-0" />}
        {warning ? `${used} · ${warning}` : used}
      </p>
    </div>
  );
}
