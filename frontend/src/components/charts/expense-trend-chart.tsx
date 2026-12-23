"use client";

import { CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import type { MonthlyExpense } from "@/features/reports/types";
import { useFormats } from "@/features/settings/formats";
import { vi } from "@/messages/vi";
import { axisMoney, monthLabel, toPlot } from "./chart-data";
import { AXIS, ChartTable, ChartTooltip } from "./chart-parts";

const text = vi.charts;
const COLOR = "var(--chart-primary)";

/** Tổng chi của từng tháng. */
export function ExpenseTrendChart({ months }: { months: MonthlyExpense[] }) {
  const { numberFormat } = useFormats();
  return (
    <>
      <div className="h-56">
        <ResponsiveContainer width="100%" height="100%">
          <LineChart data={months} margin={{ top: 8, right: 0, bottom: 0, left: 0 }} title={text.trend}>
            <CartesianGrid vertical={false} stroke="var(--border)" />
            <XAxis dataKey="month" {...AXIS} padding={{ left: 28, right: 28 }} minTickGap={8} tickFormatter={monthLabel} />
            <YAxis {...AXIS} width="auto" tickFormatter={(value: number) => axisMoney(value, numberFormat)} />
            <Tooltip
              cursor={{ stroke: "var(--subtle)", strokeWidth: 1 }}
              isAnimationActive={false}
              content={({ active, payload }) => {
                const point = payload?.[0]?.payload as MonthlyExpense | undefined;
                return active && point ? <ChartTooltip title={monthLabel(point.month)} series={[{ name: text.expense, color: COLOR, value: point.expense }]} /> : null;
              }}
            />
            <Line
              name={text.expense}
              dataKey={(point: MonthlyExpense) => toPlot(point.expense)}
              stroke={COLOR}
              strokeWidth={2}
              strokeLinecap="round"
              dot={{ r: 5, fill: COLOR, stroke: "var(--card)", strokeWidth: 2 }}
              activeDot={{ r: 6, fill: COLOR, stroke: "var(--card)", strokeWidth: 2 }}
              isAnimationActive={false}
            />
          </LineChart>
        </ResponsiveContainer>
      </div>
      <ChartTable caption={text.trend} columns={[text.month, text.expense]} rows={months.map(({ month, expense }) => ({ label: monthLabel(month), values: [expense] }))} />
    </>
  );
}
