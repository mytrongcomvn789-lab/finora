import { ChartPie } from "lucide-react";
import Link from "next/link";
import { Money } from "@/components/common/money";
import { ProgressBar } from "@/components/common/progress-bar";
import { EmptyState } from "@/components/common/states";
import { buttonVariants } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import type { Overview } from "@/features/reports/types";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

const text = vi.dashboard;
const MAX_SHOWN = 5;

/** Các ngân sách dùng nhiều nhất trong kỳ hiện tại. */
export function BudgetProgress({ budgets, className }: Pick<Overview, "budgets"> & { className?: string }) {
  return (
    <Card title={text.budgets} description={text.budgetsHint} className={className}>
      {budgets.length === 0 ? (
        <EmptyState
          bare
          icon={ChartPie}
          title={text.noBudgets}
          description={vi.budgets.emptyHint}
          action={<Link href="/budgets" className={cn(buttonVariants({ variant: "secondary" }), "max-md:h-11")}>{text.goToBudgets}</Link>}
        />
      ) : (
        <>
          <ul className="flex flex-col gap-1">
            {budgets.slice(0, MAX_SHOWN).map(({ budgetId, name, amount, spent, usagePercent, level }) => (
              <li key={budgetId}>
                <Link href={`/budgets/${budgetId}`} className="-mx-2 block rounded-lg px-2 py-2 transition-colors duration-150 hover:bg-surface">
                  <div className="mb-1.5 flex flex-wrap items-baseline justify-between gap-x-3 text-sm">
                    <span className="min-w-0 truncate font-medium">{name}</span>
                    <span className="text-muted-foreground"><Money value={spent} className="font-medium text-foreground" /> / <Money value={amount} /></span>
                  </div>
                  <ProgressBar label={vi.budgets.progressOf(name)} percent={usagePercent} level={level} />
                </Link>
              </li>
            ))}
          </ul>
          <Link href="/budgets" className={cn(buttonVariants({ variant: "link" }), "mt-2 h-11 px-0")}>{text.viewAll} ›</Link>
        </>
      )}
    </Card>
  );
}
