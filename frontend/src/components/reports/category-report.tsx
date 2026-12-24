"use client";

import { ArrowDownLeft, ArrowUpRight, ChartPie, Trophy } from "lucide-react";
import dynamic from "next/dynamic";
import Link from "next/link";
import { CategoryIcon } from "@/components/categories/category-icon";
import { percentLabel, toSlices } from "@/components/charts/chart-data";
import { KpiCard } from "@/components/common/kpi-card";
import { Money } from "@/components/common/money";
import { EmptyState, SkeletonBlock } from "@/components/common/states";
import { Card } from "@/components/ui/card";
import type { ReportFilters } from "@/features/reports/filters";
import { useCategoryReport } from "@/features/reports/queries";
import { useFormats } from "@/features/settings/formats";
import { toSearch } from "@/features/transactions/filters";
import { formatRange } from "@/lib/date";
import { vi } from "@/messages/vi";
import { ReportResult } from "./report-result";

const text = vi.reports;
const CategoryDonut = dynamic(() => import("@/components/charts/category-donut").then((module) => module.CategoryDonut), {
  ssr: false,
  loading: () => <SkeletonBlock className="mx-auto size-48 rounded-full" />,
});

export function CategoryReport({ filters }: { filters: ReportFilters }) {
  const { dateFormat, numberFormat } = useFormats();
  return (
    <ReportResult report={useCategoryReport(filters)}>
      {({ from, to, categoryType, total, items }) => {
        const income = categoryType === "INCOME";
        const title = income ? text.incomeByCategory : vi.charts.byCategory;
        if (items.length === 0) return <EmptyState icon={ChartPie} title={income ? text.noIncome : vi.dashboard.noExpense} description={text.emptyHint} />;
        const [top] = items;
        return (
          <>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 md:gap-6">
              <KpiCard
                label={income ? vi.dashboard.totalIncome : vi.dashboard.totalExpense}
                value={total}
                hint={formatRange(from, to, dateFormat)}
                icon={income ? ArrowDownLeft : ArrowUpRight}
                className={income ? "text-income" : "text-expense"}
              />
              <KpiCard label={text.topCategory} value={top.total} hint={`${top.name} · ${percentLabel(top.percent, numberFormat)}`} icon={Trophy} />
            </div>
            <div className="grid grid-cols-1 items-start gap-4 md:gap-6 xl:grid-cols-3">
              <Card title={title} className="min-w-0"><CategoryDonut slices={toSlices(items)} total={total} title={title} totalLabel={income ? vi.charts.totalIncome : vi.charts.totalExpense} /></Card>
              <Card title={text.details} description={text.categoryHint} className="min-w-0 xl:col-span-2">
                <ul>
                  {items.map(({ categoryId, name, color, icon, status, total: amount, percent, transactionCount }) => (
                    <li key={categoryId}>
                      <Link
                        href={`/transactions${toSearch({ from, to, type: [categoryType], categoryId, walletId: filters.walletId })}`}
                        className="-mx-2 flex min-h-14 items-center gap-3 rounded-lg px-2 py-2 text-sm transition-colors duration-150 hover:bg-surface"
                      >
                        <CategoryIcon icon={icon} color={color} />
                        <span className="min-w-0 flex-1">
                          <span className="block truncate font-medium">{status === "ARCHIVED" ? vi.transactions.archivedOption(name) : name}</span>
                          <span className="text-xs text-muted-foreground">{vi.transactions.count(transactionCount)}</span>
                        </span>
                        <span className="text-right">
                          <Money value={amount} className="block font-medium" />
                          <span className="text-xs text-muted-foreground tabular-nums">{percentLabel(percent, numberFormat)}</span>
                        </span>
                      </Link>
                    </li>
                  ))}
                </ul>
              </Card>
            </div>
          </>
        );
      }}
    </ReportResult>
  );
}
