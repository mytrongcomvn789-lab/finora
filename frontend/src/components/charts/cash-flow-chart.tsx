"use client";

import { Bar, CartesianGrid, ComposedChart, Line, ReferenceLine, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import type { BucketUnit, CashFlowPoint } from "@/features/reports/types";
import { useFormats } from "@/features/settings/formats";
import { vi } from "@/messages/vi";
import { axisMoney, bucketLabel, bucketTick, toPlot } from "./chart-data";
import { AXIS, ChartTooltip, Legend } from "./chart-parts";

const text = vi.charts;
const SURPLUS = { name: text.surplus, color: "var(--chart-income)" };
const DEFICIT = { name: text.deficit, color: "var(--chart-expense)" };
const CUMULATIVE = { name: text.cumulative, color: "var(--chart-primary)" };
const isDeficit = ({ net }: CashFlowPoint) => net.startsWith("-");
// Mỗi mốc chỉ có một trong hai cột; chung stackId để cả hai nằm giữa mốc
const BAR = { stackId: "net", maxBarSize: 24, radius: [4, 4, 0, 0] as [number, number, number, number], isAnimationActive: false };

/** Dòng tiền ròng từng kỳ và cộng dồn từ đầu khoảng. Bảng số liệu do nơi dùng đặt bên dưới. */
export function CashFlowChart({ points, unit }: { points: CashFlowPoint[]; unit: BucketUnit }) {
  const { dateFormat, numberFormat } = useFormats();
  return (
    <>
      <Legend items={[SURPLUS, DEFICIT, CUMULATIVE]} />
      <div className="h-72">
        <ResponsiveContainer width="100%" height="100%">
          <ComposedChart data={points} barCategoryGap="12%" margin={{ top: 8, right: 0, bottom: 0, left: 0 }} title={text.cashFlow}>
            <CartesianGrid vertical={false} stroke="var(--border)" />
            <XAxis dataKey="bucket" {...AXIS} minTickGap={16} tickFormatter={(bucket: string) => bucketTick(bucket, unit, dateFormat)} />
            <YAxis {...AXIS} width="auto" tickFormatter={(value: number) => axisMoney(value, numberFormat)} />
            <ReferenceLine y={0} stroke="var(--subtle)" />
            <Tooltip
              cursor={{ fill: "var(--border)", opacity: 0.5, stroke: "none" }}
              isAnimationActive={false}
              content={({ active, payload }) => {
                const point = payload?.[0]?.payload as CashFlowPoint | undefined;
                return active && point ? (
                  <ChartTooltip
                    title={bucketLabel(point.bucket, unit, dateFormat)}
                    series={[{ name: text.net, color: (isDeficit(point) ? DEFICIT : SURPLUS).color, value: point.net }, { ...CUMULATIVE, value: point.cumulativeNet }]}
                  />
                ) : null;
              }}
            />
            <Bar name={SURPLUS.name} dataKey={(point: CashFlowPoint) => (isDeficit(point) ? null : toPlot(point.net))} fill={SURPLUS.color} {...BAR} />
            <Bar name={DEFICIT.name} dataKey={(point: CashFlowPoint) => (isDeficit(point) ? toPlot(point.net) : null)} fill={DEFICIT.color} {...BAR} />
            <Line
              name={CUMULATIVE.name}
              dataKey={(point: CashFlowPoint) => toPlot(point.cumulativeNet)}
              stroke={CUMULATIVE.color}
              strokeWidth={2}
              strokeLinecap="round"
              // Chỉ một mốc thì không có đường nối, phải vẽ điểm mới thấy
              dot={points.length === 1 ? { r: 5, fill: CUMULATIVE.color, stroke: "var(--card)", strokeWidth: 2 } : false}
              activeDot={{ r: 5, fill: CUMULATIVE.color, stroke: "var(--card)", strokeWidth: 2 }}
              isAnimationActive={false}
            />
          </ComposedChart>
        </ResponsiveContainer>
      </div>
    </>
  );
}
