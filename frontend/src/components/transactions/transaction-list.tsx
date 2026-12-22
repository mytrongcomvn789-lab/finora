"use client";

import { useEffect } from "react";
import { Pagination } from "@/components/common/pagination";
import { ErrorState, SkeletonBlock } from "@/components/common/states";
import { useTransactions } from "@/features/transactions/queries";
import type { TransactionFilters } from "@/features/transactions/types";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";
import { TransactionTable } from "./transaction-table";

type TransactionListProps = {
  filters: TransactionFilters;
  onPageChange: (page: number) => void;
  /** Có khi đang xem lịch sử của một ví. */
  walletId?: number;
  returnTo: string;
  empty: React.ReactNode;
};

/** Bảng giao dịch kèm phân trang và các trạng thái tải, lỗi, trống. */
export function TransactionList({ filters, onPageChange, walletId, returnTo, empty }: TransactionListProps) {
  const { data, error, isPending, isPlaceholderData, refetch } = useTransactions(filters);

  // Xoá hết giao dịch của trang cuối, hoặc mở liên kết cũ, thì trang đang xem không còn nữa
  const lastPage = data && !isPlaceholderData ? Math.max(data.totalPages - 1, 0) : null;
  const gone = lastPage !== null && (filters.page ?? 0) > lastPage;
  useEffect(() => {
    if (gone) onPageChange(lastPage);
  }, [gone, lastPage, onPageChange]);

  if (isPending) return <div className="flex flex-col gap-3">{[1, 2, 3, 4, 5].map((key) => <SkeletonBlock key={key} className="h-11" />)}</div>;
  if (!data) return <ErrorState message={error?.message ?? vi.errors.unexpected} onRetry={() => refetch()} />;
  if (data.totalElements === 0) return empty;
  return (
    <div aria-busy={isPlaceholderData} className={cn("transition-opacity duration-150", isPlaceholderData && "opacity-60")}>
      <TransactionTable items={data.items} walletId={walletId} returnTo={returnTo} />
      <Pagination page={data} onChange={onPageChange} />
    </div>
  );
}
