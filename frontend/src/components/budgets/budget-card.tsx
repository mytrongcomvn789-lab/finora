"use client";

import { ChevronRight } from "lucide-react";
import Link from "next/link";
import { Money } from "@/components/common/money";
import type { Budget } from "@/features/budgets/types";
import { useFormats } from "@/features/settings/formats";
import { formatDate, formatRange } from "@/lib/date";
import { vi } from "@/messages/vi";
import { BudgetIcon, BudgetUsage, scopeName } from "./budget-usage";

const text = vi.budgets;

export function BudgetCard({ budget }: { budget: Budget }) {
  const { dateFormat } = useFormats();
  const { currentPeriod, startDate, endDate } = budget;
  return (
    <Link
      href={`/budgets/${budget.id}`}
      className="flex h-full flex-col gap-4 rounded-2xl border bg-card p-5 shadow-card transition-colors duration-150 hover:bg-surface"
    >
      <div className="flex items-center gap-3">
        <BudgetIcon category={budget.category} />
        <div className="min-w-0 flex-1">
          <p className="truncate font-medium">{budget.name}</p>
          <p className="truncate text-sm text-muted-foreground">{scopeName(budget)} · {text.periods[budget.period]}</p>
        </div>
        <ChevronRight aria-hidden size={16} strokeWidth={1.5} className="shrink-0 text-muted-foreground" />
      </div>
      {currentPeriod ? (
        <>
          <p className="text-xs text-muted-foreground tabular-nums">{formatRange(currentPeriod.periodStart, currentPeriod.periodEnd, dateFormat)}</p>
          <BudgetUsage name={budget.name} amount={budget.amount} usage={currentPeriod} />
        </>
      ) : (
        <>
          <Money value={budget.amount} className="text-xl font-medium" />
          <p className="text-sm text-muted-foreground">
            {endDate ? formatRange(startDate, endDate, dateFormat) : text.startsOn(formatDate(startDate, dateFormat))}
          </p>
        </>
      )}
    </Link>
  );
}
