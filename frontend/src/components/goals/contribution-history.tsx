"use client";

import { ArrowDownLeft, ArrowUpRight, Pencil, PiggyBank, Trash2 } from "lucide-react";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { ActionMenu } from "@/components/common/action-menu";
import { Money } from "@/components/common/money";
import { Pagination } from "@/components/common/pagination";
import { EmptyState, ErrorState, SkeletonBlock } from "@/components/common/states";
import { useDeleteWithUndo } from "@/components/transactions/use-delete-with-undo";
import { Card } from "@/components/ui/card";
import { useContributions } from "@/features/goals/queries";
import type { Contribution } from "@/features/goals/types";
import { useFormats } from "@/features/settings/formats";
import { editPath } from "@/features/transactions/filters";
import { formatRelativeDate } from "@/lib/date";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

const text = vi.goals;

export function ContributionHistory({ goalId }: { goalId: number }) {
  return <Card title={text.history}><History goalId={goalId} /></Card>;
}

function History({ goalId }: { goalId: number }) {
  const [page, setPage] = useState(0);
  const { data, error, isPending, isPlaceholderData, refetch } = useContributions(goalId, page);
  const remove = useDeleteWithUndo();

  // Xoá hết trang cuối thì trang đang xem không còn nữa
  const lastPage = data && !isPlaceholderData ? Math.max(data.totalPages - 1, 0) : null;
  if (lastPage !== null && page > lastPage) setPage(lastPage);

  if (isPending) return <div className="flex flex-col gap-3">{[1, 2, 3].map((key) => <SkeletonBlock key={key} className="h-14" />)}</div>;
  if (!data) return <ErrorState message={error?.message ?? vi.errors.unexpected} onRetry={() => refetch()} />;
  if (data.totalElements === 0) return <EmptyState bare icon={PiggyBank} title={text.noHistory} description={text.noHistoryHint} />;
  return (
    <div aria-busy={isPlaceholderData} className={cn("transition-opacity duration-150", isPlaceholderData && "opacity-60")}>
      <ul className="divide-y">
        {data.items.map((item) => (
          <Row key={item.id} item={item} returnTo={`/goals/${goalId}`} onDelete={() => remove(item.transactionId)} />
        ))}
      </ul>
      <Pagination page={data} onChange={setPage} />
    </div>
  );
}

function Row({ item, returnTo, onDelete }: { item: Contribution; returnTo: string; onDelete: () => void }) {
  const router = useRouter();
  const { dateFormat } = useFormats();
  const { direction, amount, contributionDate, transactionId, counterpartWallet, note } = item;
  const deposit = direction === "DEPOSIT";
  const Icon = deposit ? ArrowDownLeft : ArrowUpRight;
  const { row } = text.contribution[direction];
  return (
    <li className="flex items-center gap-3 py-2.5">
      <span aria-hidden className="flex size-9 shrink-0 items-center justify-center rounded-full border bg-surface text-muted-foreground">
        <Icon size={20} strokeWidth={1.5} />
      </span>
      <div className="min-w-0 flex-1">
        <p className="text-sm font-medium wrap-break-word">{row(counterpartWallet.name)}</p>
        {note && <p className="truncate text-xs text-muted-foreground">{note}</p>}
      </div>
      <div className="shrink-0 text-right">
        {/* Góp và rút không phải thu chi nên không dùng màu xanh, đỏ */}
        <Money value={deposit ? amount : `-${amount}`} sign="always" className="text-sm font-medium" />
        <p className="text-xs text-muted-foreground tabular-nums">{formatRelativeDate(contributionDate, dateFormat)}</p>
      </div>
      <ActionMenu
        label={vi.common.actionsFor(row(counterpartWallet.name))}
        actions={[
          { label: vi.common.edit, icon: Pencil, onSelect: () => router.push(editPath(transactionId, returnTo)) },
          { label: vi.common.delete, icon: Trash2, danger: true, onSelect: onDelete },
        ]}
        className="-mr-2 shrink-0"
      />
    </li>
  );
}
