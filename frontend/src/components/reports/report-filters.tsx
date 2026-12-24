"use client";

import { DatePicker } from "@/components/common/date-picker";
import { CategoryFilter, WalletFilter } from "@/components/common/filter-selects";
import { Select } from "@/components/ui/select";
import { useCategories } from "@/features/categories/queries";
import { categoryTypeOf, rangeDates, REPORT_RANGES, type FlowType, type ReportFilters as Filters, type ReportRangeName } from "@/features/reports/filters";
import { vi } from "@/messages/vi";

const text = vi.reports;

/** Chỉ hiện bộ lọc có tác dụng với tab đang xem. `onChange` nhận phần thay đổi. */
export function ReportFilters({ filters, onChange }: { filters: Filters; onChange: (changes: Partial<Filters>) => void }) {
  const { tab, range, from, to, walletId, categoryId } = filters;
  const categories = useCategories().data ?? [];
  const flow = tab === "income-expense" || tab === "cash-flow";
  const changeType = (type: FlowType | undefined) => {
    // Danh mục thu không còn hợp khi chuyển sang chỉ xem chi, và ngược lại
    const mismatch = type && categories.some((category) => category.id === categoryId && category.type !== type);
    onChange(mismatch ? { type, categoryId: undefined } : { type });
  };
  return (
    <section aria-label={vi.transactions.filters} className="grid grid-cols-2 gap-2 md:grid-cols-3 xl:grid-cols-6">
      <Select
        aria-label={vi.date.range}
        value={range}
        onChange={(event) => {
          const next = event.target.value as ReportRangeName;
          // "Tuỳ chọn" bắt đầu từ khoảng đang xem rồi người dùng đổi từng ngày
          onChange(next === "CUSTOM" ? { range: next } : { range: next, ...rangeDates(next) });
        }}
        className="max-md:h-11"
      >
        {REPORT_RANGES.map((name) => <option key={name} value={name}>{text.ranges[name]}</option>)}
      </Select>
      {range === "CUSTOM" && (
        <>
          <DatePicker label={vi.date.from} value={from} max={to} onChange={(value) => onChange({ from: value })} />
          <DatePicker label={vi.date.to} value={to} min={from} onChange={(value) => onChange({ to: value })} />
        </>
      )}
      <WalletFilter value={walletId} onChange={(id) => onChange({ walletId: id })} required={tab === "wallet"} />
      {tab !== "wallet" && (
        <Select
          aria-label={text.type}
          value={(tab === "category" ? categoryTypeOf(filters) : filters.type) ?? ""}
          onChange={(event) => changeType((event.target.value || undefined) as FlowType | undefined)}
          className="max-md:h-11"
        >
          {flow && <option value="">{text.bothTypes}</option>}
          {(["EXPENSE", "INCOME"] as const).map((type) => <option key={type} value={type}>{vi.categories.types[type]}</option>)}
        </Select>
      )}
      {flow && <CategoryFilter value={categoryId} onChange={(id) => onChange({ categoryId: id })} type={filters.type} />}
    </section>
  );
}
