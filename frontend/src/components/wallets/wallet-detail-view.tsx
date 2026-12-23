"use client";

import { Archive, ArchiveRestore, ChevronLeft, ChevronRight, Pencil, Scale, Trash2 } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { toast } from "sonner";
import { ActionMenu, type MenuAction } from "@/components/common/action-menu";
import { ConfirmDialog } from "@/components/common/confirm-dialog";
import { Money } from "@/components/common/money";
import { ErrorState, SkeletonBlock } from "@/components/common/states";
import { PageHeader } from "@/components/layout/page-header";
import { WalletTransactions } from "@/components/transactions/wallet-transactions";
import { Badge } from "@/components/ui/badge";
import { Button, buttonVariants } from "@/components/ui/button";
import { useArchiveWallet, useDeleteWallet, useUnarchiveWallet, useWallet } from "@/features/wallets/queries";
import type { Wallet } from "@/features/wallets/types";
import { ApiError } from "@/lib/api-client";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";
import { AdjustBalanceDialog } from "./adjust-balance-dialog";
import { NegativeBadge } from "./wallet-card";
import { WalletBalanceHistory } from "./wallet-balance-history";
import { WalletFormDialog } from "./wallet-form-dialog";

const text = vi.wallets;

export function WalletDetailView({ id }: { id: number }) {
  const { data: wallet, error, isPending, refetch } = useWallet(id);
  const missing = error instanceof ApiError && error.status === 404;
  return (
    <>
      <Link href="/wallets" className={cn(buttonVariants({ variant: "link" }), "mb-2 h-11 px-0")}>
        <ChevronLeft aria-hidden size={16} strokeWidth={1.5} />
        {text.back}
      </Link>
      {wallet && !missing ? <WalletDetail wallet={wallet} /> : (
        <>
          <PageHeader title={text.detail} />
          {isPending
            ? <div className="flex flex-col gap-6"><SkeletonBlock className="h-40" /><SkeletonBlock className="h-80" /></div>
            : <ErrorState message={error?.message ?? vi.errors.unexpected} onRetry={() => refetch()} />}
        </>
      )}
    </>
  );
}

function WalletDetail({ wallet }: { wallet: Wallet }) {
  const router = useRouter();
  const [open, setOpen] = useState<"edit" | "adjust" | "delete" | null>(null);
  const close = () => setOpen(null);
  const archive = useArchiveWallet();
  const unarchive = useUnarchiveWallet();
  const remove = useDeleteWallet();
  const active = wallet.status === "ACTIVE";

  const archiveNow = () => archive.mutateAsync(wallet.id).then(() => toast.success(text.archivedDone));
  const showError = (error: Error) => toast.error(error.message);
  const actions: MenuAction[] = [
    { label: vi.common.edit, icon: Pencil, onSelect: () => setOpen("edit") },
    active
      ? { label: vi.common.archive, icon: Archive, onSelect: () => archiveNow().catch(showError) }
      : { label: vi.common.unarchive, icon: ArchiveRestore, onSelect: () => unarchive.mutateAsync(wallet.id).then(() => toast.success(text.unarchivedDone), showError) },
    { label: vi.common.delete, icon: Trash2, danger: true, onSelect: () => setOpen("delete") },
  ];

  return (
    <div className="flex flex-col gap-6">
      <section className="rounded-2xl border bg-card p-5 shadow-card md:p-6">
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0">
            <h1 className="text-2xl font-semibold tracking-tight wrap-break-word">{wallet.name}</h1>
            <p className="mt-1 flex flex-wrap items-center gap-2 text-sm text-muted-foreground">
              {text.types[wallet.type]}
              {!active && <Badge>{text.archived}</Badge>}
            </p>
          </div>
          <ActionMenu label={vi.common.actionsFor(wallet.name)} actions={actions} className="-mt-1 -mr-2 shrink-0" />
        </div>
        <p className="mt-5 text-sm text-muted-foreground">{text.balance}</p>
        <div className="mt-1 flex flex-wrap items-center gap-3">
          <Money value={wallet.currentBalance} className={cn("text-3xl font-light md:text-4xl", wallet.isNegative && "text-expense")} />
          {wallet.isNegative && <NegativeBadge />}
        </div>
        <p className="mt-2 text-sm text-muted-foreground">{text.openingBalance}: <Money value={wallet.initialBalance} /></p>
        {wallet.description && <p className="mt-3 text-sm wrap-break-word whitespace-pre-line">{wallet.description}</p>}
        {wallet.linkedGoalId !== null && (
          <Link href={`/goals/${wallet.linkedGoalId}`} className={cn(buttonVariants({ variant: "link" }), "mt-2 flex h-11 w-fit px-0")}>
            {text.viewGoal}
            <ChevronRight aria-hidden size={16} strokeWidth={1.5} />
          </Link>
        )}
        {active && (
          <Button variant="secondary" onClick={() => setOpen("adjust")} className="mt-5 max-md:h-11">
            <Scale aria-hidden size={20} strokeWidth={1.5} />
            {text.adjust}
          </Button>
        )}
      </section>
      <WalletBalanceHistory walletId={wallet.id} />
      <WalletTransactions walletId={wallet.id} />

      {open === "edit" && <WalletFormDialog wallet={wallet} onClose={close} />}
      {open === "adjust" && <AdjustBalanceDialog wallet={wallet} onClose={close} />}
      {open === "delete" && (
        <ConfirmDialog
          title={text.deleteTitle(wallet.name)}
          description={text.deleteHint}
          onConfirm={async () => {
            await remove.mutateAsync(wallet.id);
            toast.success(text.deleted);
            router.replace("/wallets");
          }}
          blocked={{
            reasons: {
              // Ví của mục tiêu thường cũng đã có giao dịch; mục tiêu là lý do dễ hiểu hơn
              WALLET_HAS_TRANSACTIONS: wallet.linkedGoalId !== null ? text.deleteBlockedByGoal : text.deleteBlocked,
              WALLET_LINKED_TO_GOAL: text.deleteBlockedByGoal,
              WALLET_IN_USE_BY_RECURRING: text.deleteBlockedByRecurring,
            },
            alternative: active ? { hint: text.archiveHint, label: vi.common.archive, onSelect: archiveNow } : undefined,
          }}
          onClose={close}
        />
      )}
    </div>
  );
}
