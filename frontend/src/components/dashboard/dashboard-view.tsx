"use client";

import { ArrowDownLeft, ArrowUpRight, ChartColumn, ChartPie, Scale, TriangleAlert, Wallet as WalletIcon } from "lucide-react";
import dynamic from "next/dynamic";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useMemo } from "react";
import { KpiCard } from "@/components/common/kpi-card";
import { Money } from "@/components/common/money";
import { EmptyState, ErrorState, SkeletonBlock } from "@/components/common/states";
import { buttonVariants } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { useOverview } from "@/features/reports/queries";
import { parseRange, rangeSearch, type OverviewRange } from "@/features/reports/range";
import type { Overview } from "@/features/reports/types";
import { useFormats } from "@/features/settings/formats";
import { useWallets } from "@/features/wallets/queries";
import { formatRange } from "@/lib/date";
import { isZero } from "@/lib/money";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";
import { BudgetProgress } from "./budget-progress";
import { CategoryBreakdown } from "./category-breakdown";
import { OverviewRangeFilter } from "./overview-range-filter";
import { RecentTransactions } from "./recent-transactions";

const text = vi.dashboard;
const PATH = "/dashboard";

// Thư viện biểu đồ khá nặng: tải sau để số liệu hiện trước
const loading = () => <SkeletonBlock className="h-64" />;
const IncomeExpenseChart = dynamic(() => import("@/components/charts/income-expense-chart").then((module) => module.IncomeExpenseChart), { ssr: false, loading });
const ExpenseTrendChart = dynamic(() => import("@/components/charts/expense-trend-chart").then((module) => module.ExpenseTrendChart), { ssr: false, loading });

export function DashboardView() {
  const wallets = useWallets();
  if (wallets.data?.items.length === 0) {
    return (
      <EmptyState
        icon={WalletIcon}
        title={text.welcome}
        description={text.welcomeHint}
        action={<Link href="/wallets" className={cn(buttonVariants(), "max-md:h-11")}>{vi.transactions.goToWallets}</Link>}
      />
    );
  }
  return <DashboardContent />;
}

function DashboardContent() {
  const search = useSearchParams().toString();
  const range = useMemo(() => parseRange(new URLSearchParams(search)), [search]);
  const { data, error, isPending, isPlaceholderData, refetch } = useOverview(range);
  const change = (next: OverviewRange) => window.history.replaceState(null, "", PATH + rangeSearch(next));
  return (
    <div className="flex flex-col gap-4 md:gap-6">
      <OverviewRangeFilter value={range} onChange={change} />
      {isPending ? <LoadingOverview /> : !data ? (
        <ErrorState message={error?.message ?? vi.errors.unexpected} onRetry={() => refetch()} />
      ) : (
        <div aria-busy={isPlaceholderData} className={cn("flex flex-col gap-4 transition-opacity duration-150 md:gap-6", isPlaceholderData && "opacity-60")}>
          <OverviewSections overview={data} />
        </div>
      )}
      <RecentTransactions returnTo={PATH + rangeSearch(range)} />
    </div>
  );
}

function OverviewSections({ overview }: { overview: Overview }) {
  const { dateFormat } = useFormats();
  const { from, to, negativeWallets, incomeExpenseSeries, expenseByCategory, monthlyExpenseTrend } = overview;
  const period = formatRange(from, to, dateFormat);
  const noFlow = incomeExpenseSeries.every(({ income, expense }) => isZero(income) && isZero(expense));
  return (
    <>
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 md:gap-6 xl:grid-cols-4">
        <KpiCard label={text.totalBalance} value={overview.totalBalance} hint={text.balanceHint} icon={WalletIcon} />
        <KpiCard label={text.totalIncome} value={overview.totalIncome} hint={period} icon={ArrowDownLeft} className="text-income" />
        <KpiCard label={text.totalExpense} value={overview.totalExpense} hint={period} icon={ArrowUpRight} className="text-expense" />
        <KpiCard label={text.netCashFlow} value={overview.netCashFlow} hint={text.netHint} icon={Scale} signed />
      </div>
      {negativeWallets.length > 0 && (
        <section aria-label={text.negativeWallets} className="flex gap-3 rounded-2xl bg-expense-soft p-4 text-sm text-expense-on-soft">
          <TriangleAlert aria-hidden size={20} strokeWidth={1.5} className="mt-0.5 shrink-0" />
          <div className="min-w-0">
            <p className="font-medium">{text.negativeWallets}</p>
            <ul>
              {negativeWallets.map(({ id, name, currentBalance }) => (
                <li key={id}>
                  <Link href={`/wallets/${id}`} className="inline-flex min-h-11 max-w-full flex-wrap items-center gap-x-2 underline underline-offset-4 md:min-h-8">
                    <span className="min-w-0 wrap-break-word">{name}</span>
                    <Money value={currentBalance} />
                  </Link>
                </li>
              ))}
            </ul>
          </div>
        </section>
      )}
      <div className="grid grid-cols-1 items-start gap-4 md:gap-6 xl:grid-cols-3">
        <Card title={vi.charts.incomeExpense} description={period} className="min-w-0 xl:col-span-2">
          {noFlow
            ? <EmptyState bare icon={ChartColumn} title={text.noFlow} description={text.noFlowHint} />
            : <IncomeExpenseChart points={incomeExpenseSeries} unit={overview.bucketUnit} />}
        </Card>
        <Card title={vi.charts.byCategory} description={period} className="min-w-0">
          {expenseByCategory.length === 0
            ? <EmptyState bare icon={ChartPie} title={text.noExpense} description={text.noFlowHint} />
            : <CategoryBreakdown {...overview} />}
        </Card>
      </div>
      <div className="grid grid-cols-1 items-start gap-4 md:gap-6 xl:grid-cols-2">
        {monthlyExpenseTrend.some(({ expense }) => !isZero(expense)) && (
          <Card title={vi.charts.trend} description={text.trendHint} className="min-w-0"><ExpenseTrendChart months={monthlyExpenseTrend} /></Card>
        )}
        <BudgetProgress budgets={overview.budgets} className="min-w-0 xl:only:col-span-2" />
      </div>
    </>
  );
}

function LoadingOverview() {
  return (
    <>
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 md:gap-6 xl:grid-cols-4">{[1, 2, 3, 4].map((key) => <SkeletonBlock key={key} className="h-30" />)}</div>
      <div className="grid grid-cols-1 gap-4 md:gap-6 xl:grid-cols-3">
        <SkeletonBlock className="h-96 xl:col-span-2" />
        <SkeletonBlock className="h-96" />
      </div>
    </>
  );
}
