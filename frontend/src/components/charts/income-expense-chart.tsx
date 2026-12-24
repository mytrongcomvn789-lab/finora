"use client";

import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import type { BucketUnit, IncomeExpensePoint } from "@/features/reports/types";
import { useFormats } from "@/features/settings/formats";
import { vi } from "@/messages/vi";
import { axisMoney, bucketLabel, bucketTick, toPlot } from "./chart-data";
import { AXIS, ChartTable, ChartTooltip, Legend } from "./chart-parts";

const text = vi.charts;
const INCOME = { name: text.income, color: "var(--chart-income)" };
const EXPENSE = { name: text.expense, color: "var(--chart-expense)" };
const BAR = { maxBarSize: 24, radius: [4, 4, 0, 0] as [number, number, number, number], isAnimationActive: false };

/** Cột đôi thu và chi theo ngày hoặc tháng. `table={false}` khi nơi dùng đã có bảng riêng. */
export function IncomeExpenseChart({ points, unit, table = true }: { points: IncomeExpensePoint[]; unit: BucketUnit; table?: boolean }) {
  const { dateFormat, numberFormat } = useFormats();
  return (
    <>
      <Legend items={[INCOME, EXPENSE]} />
      <div className="h-64">
        <ResponsiveContainer width="100%" height="100%">
          <BarChart data={points} barGap={1} barCategoryGap="12%" margin={{ top: 8, right: 0, bottom: 0, left: 0 }} title={text.incomeExpense}>
            <CartesianGrid vertical={false} stroke="var(--border)" />
            <XAxis dataKey="bucket" {...AXIS} minTickGap={16} tickFormatter={(bucket: string) => bucketTick(bucket, unit, dateFormat)} />
            <YAxis {...AXIS} width="auto" tickFormatter={(value: number) => axisMoney(value, numberFormat)} />
            <Tooltip
              cursor={{ fill: "var(--border)", opacity: 0.5, stroke: "none" }}
              isAnimationActive={false}
              content={({ active, payload }) => {
                const point = payload?.[0]?.payload as IncomeExpensePoint | undefined;
                return active && point
                  ? <ChartTooltip title={bucketLabel(point.bucket, unit, dateFormat)} series={[{ ...INCOME, value: point.income }, { ...EXPENSE, value: point.expense }]} />
                  : null;
              }}
            />
            <Bar name={INCOME.name} dataKey={(point: IncomeExpensePoint) => toPlot(point.income)} fill={INCOME.color} {...BAR} />
            <Bar name={EXPENSE.name} dataKey={(point: IncomeExpensePoint) => toPlot(point.expense)} fill={EXPENSE.color} {...BAR} />
          </BarChart>
        </ResponsiveContainer>
      </div>
      {table && (
        <ChartTable
          caption={text.incomeExpense}
          columns={[unit === "DAY" ? text.day : text.month, INCOME.name, EXPENSE.name]}
          rows={points.map(({ bucket, income, expense }) => ({ label: bucketLabel(bucket, unit, dateFormat), values: [income, expense] }))}
        />
      )}
    </>
  );
}
