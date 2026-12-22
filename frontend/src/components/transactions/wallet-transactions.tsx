"use client";

import { ArrowDownLeft, ArrowLeftRight, ArrowUpRight, Receipt, Scale, type LucideIcon } from "lucide-react";
import { useState } from "react";
import { CategoryIcon } from "@/components/categories/category-icon";
import { Money } from "@/components/common/money";
import { Pagination } from "@/components/common/pagination";
import { EmptyState, ErrorState, SkeletonBlock } from "@/components/common/states";
import { Card } from "@/components/ui/card";
import { useFormats } from "@/features/settings/formats";
import { useTransactions } from "@/features/transactions/queries";
import type { Transaction, TransactionType } from "@/features/transactions/types";
import { formatRelativeDate } from "@/lib/date";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

const ICONS: Record<TransactionType, LucideIcon> = { INCOME: ArrowDownLeft, EXPENSE: ArrowUpRight, TRANSFER: ArrowLeftRight, ADJUSTMENT: Scale };

/** Lịch sử của một ví. Dấu của số tiền tính theo ví này: tiền vào là `+`, tiền ra là `−`. */
export function WalletTransactions({ walletId }: { walletId: number }) {
  const [page, setPage] = useState(0);
  const { data, error, isPending, isPlaceholderData, refetch } = useTransactions({ walletId, page });
  return (
    <Card title={vi.wallets.transactions}>
      {isPending ? (
        <div className="flex flex-col gap-3">{[1, 2, 3, 4].map((key) => <SkeletonBlock key={key} className="h-11" />)}</div>
      ) : !data ? (
        <ErrorState message={error?.message ?? vi.errors.unexpected} onRetry={() => refetch()} />
      ) : data.totalElements === 0 ? (
        <EmptyState icon={Receipt} title={vi.wallets.noTransactions} description={vi.wallets.noTransactionsHint} />
      ) : (
        <>
          <ul aria-busy={isPlaceholderData} className={cn("divide-y transition-opacity duration-150", isPlaceholderData && "opacity-60")}>
            {data.items.map((transaction) => <Row key={transaction.id} transaction={transaction} walletId={walletId} />)}
          </ul>
          <Pagination page={data} onChange={setPage} />
        </>
      )}
    </Card>
  );
}

function Row({ transaction, walletId }: { transaction: Transaction; walletId: number }) {
  const { dateFormat } = useFormats();
  const { type, category, wallet, toWallet, title, displayTitle, note, amount } = transaction;
  const incoming = type === "INCOME" || (type === "TRANSFER" && toWallet?.id === walletId);
  const outgoing = type === "EXPENSE" || (type === "TRANSFER" && !incoming);
  const detail = [
    type === "TRANSFER" ? (incoming ? vi.transactions.transferFrom(wallet.name) : vi.transactions.transferTo(toWallet?.name ?? "")) : title && category?.name,
    formatRelativeDate(transaction.transactionDate, dateFormat),
  ].filter(Boolean).join(" · ");
  const TypeIcon = ICONS[type];
  return (
    <li className="flex min-h-14 items-center gap-3 py-2.5">
      {category ? <CategoryIcon icon={category.icon} color={category.color} /> : (
        <span aria-hidden className="flex size-9 shrink-0 items-center justify-center rounded-full border bg-surface text-muted-foreground">
          <TypeIcon size={20} strokeWidth={1.5} />
        </span>
      )}
      <div className="min-w-0 flex-1">
        <p className="truncate text-sm font-medium">{displayTitle}</p>
        <p className="truncate text-xs text-muted-foreground">{detail}</p>
        {note && <p className="truncate text-xs text-muted-foreground">{note}</p>}
      </div>
      <Money
        value={outgoing ? `-${amount}` : amount}
        sign="always"
        icon={TypeIcon}
        className={cn("text-sm font-medium", type === "INCOME" && "text-income", type === "EXPENSE" && "text-expense")}
      />
    </li>
  );
}
