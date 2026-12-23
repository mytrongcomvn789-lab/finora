"use client";

import { Area, AreaChart, CartesianGrid, ReferenceLine, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import type { DailyBalance } from "@/features/reports/types";
import { useFormats } from "@/features/settings/formats";
import { vi } from "@/messages/vi";
import { axisMoney, bucketLabel, bucketTick, toPlot } from "./chart-data";
import { AXIS, ChartTable, ChartTooltip } from "./chart-parts";

const text = vi.charts;
const COLOR = "var(--chart-primary)";

/** Số dư cuối mỗi ngày của một ví. */
export function WalletBalanceChart({ days }: { days: DailyBalance[] }) {
  const { numberFormat, dateFormat } = useFormats();
  return (
    <>
      <div className="h-56">
        <ResponsiveContainer width="100%" height="100%">
          <AreaChart data={days} margin={{ top: 8, right: 8, bottom: 0, left: 0 }} title={text.walletBalance}>
            <CartesianGrid vertical={false} stroke="var(--border)" />
            <XAxis dataKey="date" {...AXIS} minTickGap={24} tickFormatter={(date: string) => bucketTick(date, "DAY", dateFormat)} />
            <YAxis {...AXIS} width="auto" tickFormatter={(value: number) => axisMoney(value, numberFormat)} />
            {/* Tô từ mốc 0, nên khi ví âm phải thấy rõ mốc 0 ở đâu */}
            {days.some(({ balance }) => balance.startsWith("-")) && <ReferenceLine y={0} stroke="var(--subtle)" />}
            <Tooltip
              cursor={{ stroke: "var(--subtle)", strokeWidth: 1 }}
              isAnimationActive={false}
              content={({ active, payload }) => {
                const day = payload?.[0]?.payload as DailyBalance | undefined;
                return active && day ? <ChartTooltip title={bucketLabel(day.date, "DAY", dateFormat)} series={[{ name: text.balance, color: COLOR, value: day.balance }]} /> : null;
              }}
            />
            <Area
              name={text.balance}
              dataKey={(day: DailyBalance) => toPlot(day.balance)}
              stroke={COLOR}
              strokeWidth={2}
              strokeLinecap="round"
              fill={COLOR}
              fillOpacity={0.1}
              activeDot={{ r: 5, fill: COLOR, stroke: "var(--card)", strokeWidth: 2 }}
              isAnimationActive={false}
            />
          </AreaChart>
        </ResponsiveContainer>
      </div>
      <ChartTable
        caption={text.walletBalance}
        columns={[text.day, text.balance]}
        rows={days.map(({ date, balance }) => ({ label: bucketLabel(date, "DAY", dateFormat), values: [balance] })).reverse()}
      />
    </>
  );
}
