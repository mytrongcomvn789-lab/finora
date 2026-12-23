"use client";

import { Receipt } from "lucide-react";
import Link from "next/link";
import { EmptyState, ErrorState, SkeletonBlock } from "@/components/common/states";
import { TransactionTable } from "@/components/transactions/transaction-table";
import { buttonVariants } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { useTransactions } from "@/features/transactions/queries";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

const text = vi.dashboard;
const SIZE = 5;

export function RecentTransactions({ returnTo }: { returnTo: string }) {
  const { data, error, isPending, refetch } = useTransactions({ size: SIZE });
  return (
    <Card title={text.recent} description={text.recentHint}>
      {isPending ? (
        <div className="flex flex-col gap-3">{Array.from({ length: SIZE }, (_, key) => <SkeletonBlock key={key} className="h-11" />)}</div>
      ) : !data ? (
        <ErrorState message={error?.message ?? vi.errors.unexpected} onRetry={() => refetch()} />
      ) : data.items.length === 0 ? (
        <EmptyState
          bare
          icon={Receipt}
          title={vi.transactions.empty}
          description={vi.transactions.emptyHint}
          action={<Link href="/transactions/new" className={cn(buttonVariants(), "max-md:h-11")}>{vi.nav.addTransaction}</Link>}
        />
      ) : (
        <>
          <TransactionTable items={data.items} returnTo={returnTo} />
          <Link href="/transactions" className={cn(buttonVariants({ variant: "link" }), "mt-2 h-11 px-0")}>{text.viewAll} ›</Link>
        </>
      )}
    </Card>
  );
}
