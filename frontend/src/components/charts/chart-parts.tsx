"use client";

import { useFormats } from "@/features/settings/formats";
import { formatMoney } from "@/lib/money";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

export const AXIS = { tickLine: false, axisLine: false, tick: { fill: "var(--muted-foreground)", fontSize: 12 } } as const;

type Series = { name: string; color: string; value: string };

export function ChartTooltip({ title, series }: { title: string; series: Series[] }) {
  const { numberFormat } = useFormats();
  return (
    <div className="rounded-lg border bg-card px-3 py-2 text-xs shadow-popover">
      <p className="text-muted-foreground">{title}</p>
      {series.map(({ name, color, value }) => (
        <p key={name} className="mt-1 flex items-center gap-2">
          <span aria-hidden className="h-0.5 w-3 rounded-full" style={{ backgroundColor: color }} />
          <span className="font-medium tabular-nums">{formatMoney(value, { format: numberFormat })}</span>
          <span className="text-muted-foreground">{name}</span>
        </p>
      ))}
    </div>
  );
}

export function Legend({ items }: { items: { name: string; color: string }[] }) {
  return (
    <ul className="mb-3 flex flex-wrap gap-x-4 gap-y-1 text-xs text-muted-foreground">
      {items.map(({ name, color }) => (
        <li key={name} className="flex items-center gap-1.5">
          <span aria-hidden className="size-2.5 rounded-sm" style={{ backgroundColor: color }} />
          {name}
        </li>
      ))}
    </ul>
  );
}

type MoneyRow = { label: string; values: string[] };
type MoneyTableProps = { caption: string; columns: string[]; rows: MoneyRow[]; /** Dòng tổng ở cuối bảng. */ total?: MoneyRow; className?: string };

/** Số liệu của biểu đồ dạng bảng, cho người không phân biệt được màu hoặc dùng trình đọc màn hình. */
export function ChartTable(props: Omit<MoneyTableProps, "className">) {
  return (
    <details className="mt-3 text-sm">
      <summary className="flex min-h-11 w-fit cursor-pointer items-center text-accent-text hover:underline">{vi.charts.showTable}</summary>
      <MoneyTable {...props} className="max-h-72" />
    </details>
  );
}

/** Bảng tiền: cột đầu là nhãn, các cột sau là số tiền. Hẹp quá thì cuộn ngang trong khung. */
export function MoneyTable({ caption, columns, rows, total, className }: MoneyTableProps) {
  const { numberFormat } = useFormats();
  const cells = ({ label, values }: MoneyRow) => (
    <>
      <th scope="row" className="py-2 pr-3 text-left [font-weight:inherit] whitespace-nowrap">{label}</th>
      {values.map((value, index) => <td key={index} className="py-2 pl-3 text-right whitespace-nowrap">{formatMoney(value, { format: numberFormat })}</td>)}
    </>
  );
  return (
    // Cuộn được bằng bàn phím nên cần nhận focus
    <div tabIndex={0} role="region" aria-label={vi.charts.tableOf(caption)} className={cn("overflow-auto text-sm", className)}>
      <table className="w-full tabular-nums">
        <caption className="sr-only">{caption}</caption>
        <thead className="border-b text-xs text-muted-foreground">
          <tr>{columns.map((column, index) => <th key={column} scope="col" className={index ? "py-2 pl-3 text-right font-medium" : "py-2 text-left font-medium"}>{column}</th>)}</tr>
        </thead>
        <tbody className="divide-y font-normal">{rows.map((row) => <tr key={row.label}>{cells(row)}</tr>)}</tbody>
        {total && <tfoot className="border-t font-medium"><tr>{cells(total)}</tr></tfoot>}
      </table>
    </div>
  );
}
