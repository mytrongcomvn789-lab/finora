"use client";

import { ChevronLeft, Pencil, Receipt, Trash2 } from "lucide-react";
import dynamic from "next/dynamic";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { toast } from "sonner";
import { ActionMenu } from "@/components/common/action-menu";
import { ConfirmDialog } from "@/components/common/confirm-dialog";
import { FormField } from "@/components/common/form-field";
import { Money } from "@/components/common/money";
import { EmptyState, ErrorState, SkeletonBlock } from "@/components/common/states";
import { PageHeader } from "@/components/layout/page-header";
import { TransactionList } from "@/components/transactions/transaction-list";
import { buttonVariants } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Select } from "@/components/ui/select";
import { useBudget, useDeleteBudget } from "@/features/budgets/queries";
import type { BudgetDetail, PeriodUsage } from "@/features/budgets/types";
import { useFormats } from "@/features/settings/formats";
import { ApiError } from "@/lib/api-client";
import { formatDate, formatRange } from "@/lib/date";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";
import { BudgetFormDialog } from "./budget-form-dialog";
import { BudgetIcon, BudgetUsage, scopeName } from "./budget-usage";

const text = vi.budgets;
const BudgetHistoryChart = dynamic(() => import("@/components/charts/budget-history-chart").then((module) => module.BudgetHistoryChart), {
  ssr: false,
  loading: () => <SkeletonBlock className="h-56" />,
});

export function BudgetDetailView({ id }: { id: number }) {
  const { data: budget, error, isPending, refetch } = useBudget(id);
  const missing = error instanceof ApiError && error.status === 404;
  return (
    <>
      <Link href="/budgets" className={cn(buttonVariants({ variant: "link" }), "mb-2 h-11 px-0")}>
        <ChevronLeft aria-hidden size={16} strokeWidth={1.5} />
        {text.back}
      </Link>
      {budget && !missing ? <Detail budget={budget} /> : (
        <>
          <PageHeader title={text.detail} />
          {isPending
            ? <div className="flex flex-col gap-6"><SkeletonBlock className="h-64" /><SkeletonBlock className="h-80" /></div>
            : <ErrorState message={error?.message ?? vi.errors.unexpected} onRetry={() => refetch()} />}
        </>
      )}
    </>
  );
}

function Detail({ budget }: { budget: BudgetDetail }) {
  const router = useRouter();
  const { dateFormat } = useFormats();
  const [open, setOpen] = useState<"edit" | "delete" | null>(null);
  const [selected, setSelected] = useState<string | null>(null);
  const remove = useDeleteBudget();
  const close = () => setOpen(null);
  const periods = budget.currentPeriod ? [budget.currentPeriod, ...budget.history] : budget.history;
  // Sửa ngân sách có thể làm kỳ đang xem không còn nữa
  const viewed: PeriodUsage | undefined = periods.find(({ periodStart }) => periodStart === selected) ?? periods[0];
  const rangeOf = ({ periodStart, periodEnd }: PeriodUsage) => formatRange(periodStart, periodEnd, dateFormat);

  return (
    <div className="flex flex-col gap-6">
      <section className="rounded-2xl border bg-card p-5 shadow-card md:p-6">
        <div className="flex items-start justify-between gap-2">
          <div className="flex min-w-0 items-center gap-3">
            <BudgetIcon category={budget.category} />
            <div className="min-w-0">
              <h1 className="text-2xl font-semibold tracking-tight wrap-break-word">{budget.name}</h1>
              <p className="text-sm text-muted-foreground">{scopeName(budget)} · {text.periods[budget.period]}</p>
            </div>
          </div>
          <ActionMenu
            label={vi.common.actionsFor(budget.name)}
            actions={[
              { label: vi.common.edit, icon: Pencil, onSelect: () => setOpen("edit") },
              { label: vi.common.delete, icon: Trash2, danger: true, onSelect: () => setOpen("delete") },
            ]}
            className="-mt-1 -mr-2 shrink-0"
          />
        </div>
        <div className="mt-5 flex flex-col gap-5">
          {!viewed ? (
            <div>
              <Money value={budget.amount} className="text-3xl font-light md:text-4xl" />
              <p className="mt-2 text-sm text-muted-foreground">{text.startsOn(formatDate(budget.startDate, dateFormat))}</p>
            </div>
          ) : (
            <>
              {periods.length > 1 ? (
                <div className="sm:max-w-72">
                  <FormField label={text.viewedPeriod} hint={viewed === budget.currentPeriod ? rangeOf(viewed) : undefined}>
                    {(control) => (
                      <Select {...control} value={viewed.periodStart} onChange={(event) => setSelected(event.target.value)} className="max-md:h-11">
                        {periods.map((period) => (
                          <option key={period.periodStart} value={period.periodStart}>
                            {period === budget.currentPeriod ? text.currentPeriod : rangeOf(period)}
                          </option>
                        ))}
                      </Select>
                    )}
                  </FormField>
                </div>
              ) : <p className="text-sm text-muted-foreground tabular-nums">{rangeOf(viewed)}</p>}
              <BudgetUsage name={budget.name} amount={budget.amount} usage={viewed} large />
            </>
          )}
        </div>
      </section>
      {periods.length > 1 && (
        <Card title={vi.charts.budgetHistory} description={text.historyHint} className="min-w-0">
          <BudgetHistoryChart amount={budget.amount} period={budget.period} usages={[...periods].reverse()} />
        </Card>
      )}
      {viewed && <PeriodTransactions key={viewed.periodStart} budget={budget} from={viewed.periodStart} to={viewed.periodEnd} />}

      {open === "edit" && <BudgetFormDialog budget={budget} onClose={close} />}
      {open === "delete" && (
        <ConfirmDialog
          title={text.deleteTitle(budget.name)}
          description={text.deleteHint}
          onConfirm={async () => {
            await remove.mutateAsync(budget.id);
            toast.success(text.deleted);
            router.replace("/budgets");
          }}
          onClose={close}
        />
      )}
    </div>
  );
}

function PeriodTransactions({ budget, from, to }: { budget: BudgetDetail; from: string; to: string }) {
  const { dateFormat } = useFormats();
  const [page, setPage] = useState(0);
  return (
    <Card title={text.transactions} description={formatRange(from, to, dateFormat)}>
      <TransactionList
        filters={{ from, to, type: ["EXPENSE"], categoryId: budget.category?.id, page }}
        onPageChange={setPage}
        returnTo={`/budgets/${budget.id}`}
        empty={<EmptyState bare icon={Receipt} title={text.noTransactions} description={text.noTransactionsHint} />}
      />
    </Card>
  );
}
