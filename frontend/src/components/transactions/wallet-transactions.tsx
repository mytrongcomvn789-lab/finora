"use client";

import { Receipt } from "lucide-react";
import { useState } from "react";
import { EmptyState } from "@/components/common/states";
import { Card } from "@/components/ui/card";
import { vi } from "@/messages/vi";
import { TransactionList } from "./transaction-list";

/** Lịch sử của một ví, trong trang chi tiết ví. */
export function WalletTransactions({ walletId }: { walletId: number }) {
  const [page, setPage] = useState(0);
  return (
    <Card title={vi.wallets.transactions}>
      <TransactionList
        filters={{ walletId, page }}
        onPageChange={setPage}
        walletId={walletId}
        returnTo={`/wallets/${walletId}`}
        empty={<EmptyState bare icon={Receipt} title={vi.wallets.noTransactions} description={vi.wallets.noTransactionsHint} />}
      />
    </Card>
  );
}
