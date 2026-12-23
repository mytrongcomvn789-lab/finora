"use client";

import { Search } from "lucide-react";
import { useEffect, useState } from "react";
import { DateRangeFilter } from "@/components/common/date-range-filter";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import { useCategories } from "@/features/categories/queries";
import { hasFilters, SORTS, TRANSACTION_TYPES } from "@/features/transactions/filters";
import type { TransactionFilters as Filters } from "@/features/transactions/types";
import { useWallets } from "@/features/wallets/queries";
import { vi } from "@/messages/vi";
import { AmountFilter } from "./amount-filter";

const text = vi.transactions;
const SEARCH_DELAY_MS = 300;
const optionLabel = ({ name, status }: { name: string; status: string }) => (status === "ARCHIVED" ? text.archivedOption(name) : name);
const toId = (value: string) => (value ? Number(value) : undefined);

/** `onChange` nhận phần thay đổi; trang luôn quay về trang đầu. */
export function TransactionFilters({ filters, onChange, onClear }: { filters: Filters; onChange: (changes: Partial<Filters>) => void; onClear: () => void }) {
  const wallets = useWallets().data?.items ?? [];
  const categories = useCategories().data ?? [];
  const types = filters.type ?? [];
  return (
    <section aria-label={text.filters} className="flex flex-col gap-3">
      <div className="grid grid-cols-2 gap-2 md:grid-cols-3 xl:grid-cols-6">
        <SearchBox value={filters.q ?? ""} onChange={(q) => onChange({ q: q || undefined })} />
        <DateRangeFilter value={filters} onChange={({ from, to }) => onChange({ from, to })} />
        <Select aria-label={text.wallet} value={filters.walletId ?? ""} onChange={(event) => onChange({ walletId: toId(event.target.value) })} className="max-md:h-11">
          <option value="">{text.allWallets}</option>
          {wallets.map((wallet) => <option key={wallet.id} value={wallet.id}>{optionLabel(wallet)}</option>)}
        </Select>
        <Select aria-label={text.category} value={filters.categoryId ?? ""} onChange={(event) => onChange({ categoryId: toId(event.target.value) })} className="max-md:h-11">
          <option value="">{text.allCategories}</option>
          {(["EXPENSE", "INCOME"] as const).map((type) => (
            <optgroup key={type} label={vi.categories.types[type]}>
              {categories.filter((category) => category.type === type).map((category) => <option key={category.id} value={category.id}>{optionLabel(category)}</option>)}
            </optgroup>
          ))}
        </Select>
        <AmountFilter value={filters} onChange={onChange} />
      </div>
      <div className="flex flex-wrap items-center gap-2">
        {TRANSACTION_TYPES.map((type) => {
          const on = types.includes(type);
          return (
            <Button
              key={type}
              variant="secondary"
              aria-pressed={on}
              onClick={() => onChange({ type: on ? types.filter((item) => item !== type) : [...types, type] })}
              className="rounded-full px-4 font-normal aria-pressed:border-accent aria-pressed:bg-accent-soft aria-pressed:text-accent-text max-md:h-11"
            >
              {text.types[type]}
            </Button>
          );
        })}
        {hasFilters(filters) && <Button variant="link" onClick={onClear} className="px-2 max-md:h-11">{text.clearFilters}</Button>}
        <div className="ml-auto max-sm:w-full">
          <Select aria-label={text.sort} value={filters.sort ?? SORTS[0]} onChange={(event) => onChange({ sort: event.target.value === SORTS[0] ? undefined : event.target.value })} className="max-md:h-11">
            {SORTS.map((sort) => <option key={sort} value={sort}>{text.sorts[sort]}</option>)}
          </Select>
        </div>
      </div>
    </section>
  );
}

/** Tìm sau khi người dùng ngừng gõ một chút. */
function SearchBox({ value, onChange }: { value: string; onChange: (value: string) => void }) {
  const [draft, setDraft] = useState(value);
  // Từ khoá đổi từ bên ngoài (xoá bộ lọc, nút quay lại của trình duyệt) thì ô nhập đổi theo
  const [applied, setApplied] = useState(value);
  if (value !== applied) {
    setApplied(value);
    if (value !== draft.trim()) setDraft(value);
  }
  useEffect(() => {
    const keyword = draft.trim();
    if (keyword === applied) return;
    const timer = setTimeout(() => onChange(keyword), SEARCH_DELAY_MS);
    return () => clearTimeout(timer);
  }, [draft, applied, onChange]);
  return (
    <div className="relative col-span-2">
      <Search aria-hidden size={16} strokeWidth={1.5} className="pointer-events-none absolute inset-y-0 left-3 my-auto text-muted-foreground" />
      <Input type="search" aria-label={text.search} placeholder={text.search} maxLength={100} value={draft} onChange={(event) => setDraft(event.target.value)} className="pl-9 max-md:h-11" />
    </div>
  );
}
