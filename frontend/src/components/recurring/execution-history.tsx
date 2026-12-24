"use client";

import { ChevronRight, History } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { Money } from "@/components/common/money";
import { Pagination } from "@/components/common/pagination";
import { EmptyState, ErrorState, SkeletonBlock } from "@/components/common/states";
import { Badge } from "@/components/ui/badge";
import { buttonVariants } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { useExecutions } from "@/features/recurring/queries";
import type { Execution, ExecutionStatus } from "@/features/recurring/types";
import { useFormats } from "@/features/settings/formats";
import { editPath } from "@/features/transactions/filters";
import { formatRelativeDate } from "@/lib/date";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

const text = vi.recurring;
const VARIANTS: Partial<Record<ExecutionStatus, "accent" | "expense">> = { PENDING_CONFIRMATION: "accent", FAILED: "expense" };

export function ExecutionHistory({ ruleId }: { ruleId: number }) {
  return <Card title={text.history}><List ruleId={ruleId} /></Card>;
}

function List({ ruleId }: { ruleId: number }) {
  const [page, setPage] = useState(0);
  const { data, error, isPending, isPlaceholderData, refetch } = useExecutions(ruleId, page);
  if (isPending) return <div className="flex flex-col gap-3">{[1, 2, 3].map((key) => <SkeletonBlock key={key} className="h-14" />)}</div>;
  if (!data) return <ErrorState message={error?.message ?? vi.errors.unexpected} onRetry={() => refetch()} />;
  if (data.totalElements === 0) return <EmptyState bare icon={History} title={text.noHistory} description={text.noHistoryHint} />;
  return (
    <div aria-busy={isPlaceholderData} className={cn("transition-opacity duration-150", isPlaceholderData && "opacity-60")}>
      <ul className="divide-y">{data.items.map((item) => <Row key={item.id} item={item} returnTo={`/recurring/${ruleId}`} />)}</ul>
      <Pagination page={data} onChange={setPage} />
    </div>
  );
}

function Row({ item, returnTo }: { item: Execution; returnTo: string }) {
  const { dateFormat } = useFormats();
  const { status, scheduledDate, amount, transactionId, failureReason } = item;
  const date = formatRelativeDate(scheduledDate, dateFormat);
  const recorded = status === "COMPLETED";
  return (
    <li className="flex min-h-14 flex-wrap items-center gap-x-3 gap-y-1 py-2 text-sm">
      <span className="w-24 shrink-0 font-medium tabular-nums">{date}</span>
      <Badge variant={VARIANTS[status]}>{text.executionStatuses[status]}</Badge>
      {/* Kỳ không có giao dịch thì số tiền chưa hề được ghi */}
      <Money value={amount} className={cn("ml-auto", recorded && transactionId !== null ? "font-medium" : "text-muted-foreground")} />
      {transactionId !== null && (
        <Link href={editPath(transactionId, returnTo)} aria-label={text.openTransaction(date)} className={cn(buttonVariants({ variant: "ghost" }), "-mr-2 size-11 px-0")}>
          <ChevronRight aria-hidden size={20} strokeWidth={1.5} />
        </Link>
      )}
      {failureReason && <p className="w-full text-expense">{failureReason}</p>}
      {recorded && transactionId === null && <p className="w-full text-muted-foreground">{text.transactionDeleted}</p>}
    </li>
  );
}
