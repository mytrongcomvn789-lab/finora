"use client";

import { Bar, BarChart, CartesianGrid, ReferenceLine, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import type { BudgetPeriod, PeriodUsage } from "@/features/budgets/types";
import { useFormats } from "@/features/settings/formats";
import { formatRange } from "@/lib/date";
import { vi } from "@/messages/vi";
import { axisMoney, bucketTick, toPlot } from "./chart-data";
import { AXIS, ChartTable, ChartTooltip, Legend } from "./chart-parts";

const text = vi.charts;
const SPENT = { name: text.spent, color: "var(--chart-primary)" };
const LIMIT = { name: text.budget, color: "var(--muted-foreground)" };

/** Số đã chi của từng kỳ so với mức ngân sách, cũ trước mới sau. */
export function BudgetHistoryChart({ amount, period, usages }: { amount: string; period: BudgetPeriod; usages: PeriodUsage[] }) {
  const { dateFormat, numberFormat } = useFormats();
  const tick = (start: string) => (period === "YEARLY" ? start.slice(0, 4) : bucketTick(start, period === "MONTHLY" ? "MONTH" : "DAY", dateFormat));
  return (
    <>
      <Legend items={[SPENT, LIMIT]} />
      <div className="h-56">
        <ResponsiveContainer width="100%" height="100%">
          <BarChart data={usages} margin={{ top: 8, right: 0, bottom: 0, left: 0 }} title={text.budgetHistory}>
            <CartesianGrid vertical={false} stroke="var(--border)" />
            <XAxis dataKey="periodStart" {...AXIS} minTickGap={8} tickFormatter={tick} />
            <YAxis {...AXIS} width="auto" tickFormatter={(value: number) => axisMoney(value, numberFormat)} />
            <Tooltip
              cursor={{ fill: "var(--border)", opacity: 0.5, stroke: "none" }}
              isAnimationActive={false}
              content={({ active, payload }) => {
                const usage = payload?.[0]?.payload as PeriodUsage | undefined;
                return active && usage ? (
                  <ChartTooltip title={formatRange(usage.periodStart, usage.periodEnd, dateFormat)} series={[{ ...SPENT, value: usage.spent }, { ...LIMIT, value: amount }]} />
                ) : null;
              }}
            />
            <Bar name={SPENT.name} dataKey={(usage: PeriodUsage) => toPlot(usage.spent)} fill={SPENT.color} maxBarSize={24} radius={[4, 4, 0, 0]} isAnimationActive={false} />
            <ReferenceLine y={toPlot(amount)} stroke={LIMIT.color} strokeDasharray="4 4" ifOverflow="extendDomain" />
          </BarChart>
        </ResponsiveContainer>
      </div>
      <ChartTable
        caption={text.budgetHistory}
        columns={[text.period, text.spent, text.remaining]}
        rows={usages.map(({ periodStart, periodEnd, spent, remaining }) => ({ label: formatRange(periodStart, periodEnd, dateFormat), values: [spent, remaining] })).reverse()}
      />
    </>
  );
}
