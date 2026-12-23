"use client";

import { Receipt, SearchX } from "lucide-react";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useCallback, useMemo, useState } from "react";
import { EmptyState } from "@/components/common/states";
import { Button, buttonVariants } from "@/components/ui/button";
import { hasFilters, parseFilters, toSearch } from "@/features/transactions/filters";
import type { TransactionFilters as Filters } from "@/features/transactions/types";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";
import { TransactionFilters } from "./transaction-filters";
import { TransactionList } from "./transaction-list";

const text = vi.transactions;
const PATH = "/transactions";

/** Bộ lọc nằm trên thanh địa chỉ, nên tải lại, quay lại hay gửi liên kết đều giữ nguyên. */
export function TransactionsView() {
  const search = useSearchParams().toString();
  const filters = useMemo(() => parseFilters(new URLSearchParams(search)), [search]);
  const [clearCount, setClearCount] = useState(0);

  // Next.js đồng bộ history với useSearchParams; dùng thẳng để không phải tải lại trang từ server
  const change = useCallback((changes: Partial<Filters>) => {
    const current = parseFilters(new URLSearchParams(window.location.search));
    window.history.replaceState(null, "", PATH + toSearch({ ...current, page: undefined, ...changes }));
  }, []);
  const changePage = useCallback((page: number) => change({ page: page || undefined }), [change]);
  const clear = () => {
    window.history.replaceState(null, "", PATH + toSearch({ sort: filters.sort }));
    setClearCount((count) => count + 1);
  };

  return (
    <div className="flex flex-col gap-6">
      <TransactionFilters key={clearCount} filters={filters} onChange={change} onClear={clear} />
      <section aria-label={vi.nav.transactions} className="rounded-2xl border bg-card p-4 shadow-card md:px-6">
        <TransactionList
          filters={filters}
          onPageChange={changePage}
          returnTo={PATH + toSearch(filters)}
          empty={hasFilters(filters)
            ? <EmptyState bare icon={SearchX} title={text.noMatches} description={text.noMatchesHint} action={<Button variant="secondary" onClick={clear}>{text.clearFilters}</Button>} />
            : <EmptyState bare icon={Receipt} title={text.empty} description={text.emptyHint} action={<Link href="/transactions/new" className={cn(buttonVariants(), "max-md:h-11")}>{vi.nav.addTransaction}</Link>} />}
        />
      </section>
    </div>
  );
}
