"use client";

import { ArrowDownLeft, ArrowUpRight, ChartColumn, Scale } from "lucide-react";
import dynamic from "next/dynamic";
import { bucketLabel } from "@/components/charts/chart-data";
import { MoneyTable } from "@/components/charts/chart-parts";
import { KpiCard } from "@/components/common/kpi-card";
import { EmptyState, SkeletonBlock } from "@/components/common/states";
import { Card } from "@/components/ui/card";
import type { ReportFilters } from "@/features/reports/filters";
import { useCashFlow, useIncomeExpense } from "@/features/reports/queries";
import type { BucketUnit, IncomeExpensePoint } from "@/features/reports/types";
import { useFormats } from "@/features/settings/formats";
import { formatRange } from "@/lib/date";
import { isZero } from "@/lib/money";
import { vi } from "@/messages/vi";
import { ReportResult } from "./report-result";

const text = vi.reports;
const loading = () => <SkeletonBlock className="h-72" />;
const IncomeExpenseChart = dynamic(() => import("@/components/charts/income-expense-chart").then((module) => module.IncomeExpenseChart), { ssr: false, loading });
const CashFlowChart = dynamic(() => import("@/components/charts/cash-flow-chart").then((module) => module.CashFlowChart), { ssr: false, loading });

export function IncomeExpenseReport({ filters }: { filters: ReportFilters }) {
  const { dateFormat } = useFormats();
  return (
    <ReportResult report={useIncomeExpense(filters)}>
      {({ from, to, groupBy, totalIncome, totalExpense, netCashFlow, series }) => {
        const period = formatRange(from, to, dateFormat);
        const active = series.filter(hasFlow);
        return (
          <>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-3 md:gap-6">
              <KpiCard label={vi.dashboard.totalIncome} value={totalIncome} icon={ArrowDownLeft} className="text-income" />
              <KpiCard label={vi.dashboard.totalExpense} value={totalExpense} icon={ArrowUpRight} className="text-expense" />
              <KpiCard label={vi.dashboard.netCashFlow} value={netCashFlow} icon={Scale} signed />
            </div>
            {active.length === 0 ? <NoFlow /> : (
              <>
                <Card title={vi.charts.incomeExpense} description={period} className="min-w-0"><IncomeExpenseChart points={series} unit={groupBy} table={false} /></Card>
                <Card title={detailTitle(groupBy)} description={text.activeOnly} className="min-w-0">
                  <MoneyTable
                    caption={detailTitle(groupBy)}
                    columns={[bucketColumn(groupBy), vi.charts.income, vi.charts.expense, vi.charts.net]}
                    rows={active.map(({ bucket, income, expense, net }) => ({ label: bucketLabel(bucket, groupBy, dateFormat), values: [income, expense, net] }))}
                    total={{ label: text.total, values: [totalIncome, totalExpense, netCashFlow] }}
                  />
                </Card>
              </>
            )}
          </>
        );
      }}
    </ReportResult>
  );
}

export function CashFlowReport({ filters }: { filters: ReportFilters }) {
  const { dateFormat } = useFormats();
  return (
    <ReportResult report={useCashFlow(filters)}>
      {({ from, to, groupBy, series }) => {
        const period = formatRange(from, to, dateFormat);
        const active = series.filter(hasFlow);
        return (
          <>
            <KpiCard label={vi.dashboard.netCashFlow} value={series.at(-1)?.cumulativeNet ?? "0"} hint={vi.dashboard.netHint} icon={Scale} signed />
            {active.length === 0 ? <NoFlow /> : (
              <>
                <Card title={vi.charts.cashFlow} description={period} className="min-w-0"><CashFlowChart points={series} unit={groupBy} /></Card>
                <Card title={detailTitle(groupBy)} description={text.activeOnly} className="min-w-0">
                  <MoneyTable
                    caption={detailTitle(groupBy)}
                    columns={[bucketColumn(groupBy), vi.charts.income, vi.charts.expense, vi.charts.net, vi.charts.cumulative]}
                    rows={active.map(({ bucket, income, expense, net, cumulativeNet }) => ({ label: bucketLabel(bucket, groupBy, dateFormat), values: [income, expense, net, cumulativeNet] }))}
                  />
                </Card>
              </>
            )}
          </>
        );
      }}
    </ReportResult>
  );
}

function NoFlow() {
  return <EmptyState icon={ChartColumn} title={vi.dashboard.noFlow} description={text.emptyHint} />;
}

/** Bảng bỏ các kỳ trống cho dễ đọc; số ròng và cộng dồn không đổi ở những kỳ đó. */
const hasFlow = ({ income, expense }: IncomeExpensePoint) => !isZero(income) || !isZero(expense);
const bucketColumn = (unit: BucketUnit) => (unit === "DAY" ? vi.charts.day : vi.charts.month);
const detailTitle = (unit: BucketUnit) => (unit === "DAY" ? text.byDay : text.byMonth);
