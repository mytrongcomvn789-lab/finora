import { Wallet } from "lucide-react";
import { CategoryIcon } from "@/components/categories/category-icon";
import { Money } from "@/components/common/money";
import { ProgressBar } from "@/components/common/progress-bar";
import type { Budget, PeriodUsage } from "@/features/budgets/types";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

const text = vi.budgets;

export const scopeName = ({ category }: Budget) =>
  !category ? text.allExpenses : category.status === "ACTIVE" ? category.name : vi.transactions.archivedOption(category.name);

export function BudgetIcon({ category }: Pick<Budget, "category">) {
  return category ? <CategoryIcon icon={category.icon} color={category.color} /> : (
    <span aria-hidden className="flex size-9 shrink-0 items-center justify-center rounded-full bg-accent-soft text-accent-text">
      <Wallet size={20} strokeWidth={1.5} />
    </span>
  );
}

/** Đã chi, thanh tiến độ và phần còn lại của một kỳ. */
export function BudgetUsage({ name, amount, usage, large = false }: { name: string; amount: string; usage: PeriodUsage; large?: boolean }) {
  const { spent, remaining, usagePercent, level } = usage;
  const over = remaining.startsWith("-");
  return (
    <div className="flex flex-col gap-3">
      <p className="flex flex-wrap items-baseline gap-x-2">
        <span className="sr-only">{text.spent}</span>
        <Money value={spent} className={large ? "text-3xl font-light md:text-4xl" : "text-xl font-medium"} />
        <span className="text-sm text-muted-foreground">/ <Money value={amount} /></span>
      </p>
      <ProgressBar label={text.progressOf(name)} percent={usagePercent} level={level} />
      <p className="flex justify-between gap-3 text-sm">
        <span className="text-muted-foreground">{over ? text.over : text.remaining}</span>
        <Money value={over ? remaining.slice(1) : remaining} className={cn("font-medium", over && "text-expense")} />
      </p>
    </div>
  );
}
