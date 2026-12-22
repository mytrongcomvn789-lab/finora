import { ChevronRight, TriangleAlert } from "lucide-react";
import Link from "next/link";
import { Money } from "@/components/common/money";
import { Badge } from "@/components/ui/badge";
import type { Wallet } from "@/features/wallets/types";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";
import { WALLET_ICONS } from "./wallet-types";

export function NegativeBadge() {
  return (
    <Badge variant="expense">
      <TriangleAlert aria-hidden size={12} strokeWidth={1.5} />
      {vi.wallets.negative}
    </Badge>
  );
}

export function WalletCard({ wallet }: { wallet: Wallet }) {
  const Icon = WALLET_ICONS[wallet.type];
  return (
    <Link
      href={`/wallets/${wallet.id}`}
      className="flex h-full flex-col gap-4 rounded-2xl border bg-card p-5 shadow-card transition-colors duration-150 hover:bg-surface"
    >
      <span className="flex items-center gap-3">
        <span aria-hidden className="flex size-10 shrink-0 items-center justify-center rounded-full bg-accent-soft text-accent-text">
          <Icon size={20} strokeWidth={1.5} />
        </span>
        <span className="min-w-0 flex-1">
          <span className="block truncate font-medium">{wallet.name}</span>
          <span className="block truncate text-sm text-muted-foreground">{vi.wallets.types[wallet.type]}</span>
        </span>
        <ChevronRight aria-hidden size={16} strokeWidth={1.5} className="shrink-0 text-muted-foreground" />
      </span>
      <span className="flex flex-wrap items-center gap-2">
        <Money value={wallet.currentBalance} className={cn("text-xl font-medium", wallet.isNegative && "text-expense")} />
        {wallet.isNegative && <NegativeBadge />}
      </span>
    </Link>
  );
}
