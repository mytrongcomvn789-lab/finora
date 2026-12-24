"use client";

import { Pie, PieChart, ResponsiveContainer, Tooltip } from "recharts";
import { useFormats } from "@/features/settings/formats";
import { formatMoneyCompact } from "@/lib/money";
import { vi } from "@/messages/vi";
import { percentLabel, toPlot, type Slice } from "./chart-data";
import { ChartTooltip } from "./chart-parts";

type CategoryDonutProps = { slices: Slice[]; total: string; title?: string; totalLabel?: string };

/** Tỷ trọng theo danh mục, tổng ở giữa; mặc định là chi. Danh sách kèm số tiền do nơi dùng đặt bên cạnh. */
export function CategoryDonut({ slices, total, title = vi.charts.byCategory, totalLabel = vi.charts.totalExpense }: CategoryDonutProps) {
  const { numberFormat } = useFormats();
  return (
    <div className="relative mx-auto size-48">
      <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center">
        <span className="text-xs text-muted-foreground">{totalLabel}</span>
        <span className="text-lg font-medium">{formatMoneyCompact(total, { format: numberFormat })}</span>
      </div>
      <ResponsiveContainer width="100%" height="100%">
        <PieChart title={title}>
          <Tooltip
            isAnimationActive={false}
            wrapperStyle={{ zIndex: 10 }}
            content={({ active, payload }) => {
              const slice = payload?.[0]?.payload as Slice | undefined;
              return active && slice ? <ChartTooltip title={percentLabel(slice.percent, numberFormat)} series={[{ name: slice.name, color: slice.color, value: slice.total }]} /> : null;
            }}
          />
          <Pie
            data={slices.map((slice) => ({ ...slice, fill: slice.color }))}
            dataKey={(slice: Slice) => toPlot(slice.total)}
            nameKey="name"
            innerRadius="70%"
            outerRadius="100%"
            startAngle={90}
            endAngle={-270}
            stroke="var(--card)"
            strokeWidth={slices.length > 1 ? 2 : 0}
            isAnimationActive={false}
          />
        </PieChart>
      </ResponsiveContainer>
    </div>
  );
}
