"use client";

import { Archive, Plus, Wallet as WalletIcon } from "lucide-react";
import { useState } from "react";
import { Money } from "@/components/common/money";
import { SegmentedControl } from "@/components/common/segmented-control";
import { EmptyState, ErrorState, SkeletonBlock } from "@/components/common/states";
import { PageHeader } from "@/components/layout/page-header";
import { Button } from "@/components/ui/button";
import { useWallets } from "@/features/wallets/queries";
import type { Wallet, WalletList } from "@/features/wallets/types";
import { vi } from "@/messages/vi";
import { WalletCard } from "./wallet-card";
import { WalletFormDialog } from "./wallet-form-dialog";

const text = vi.wallets;
const STATUSES = [{ value: "ACTIVE", label: text.active }, { value: "ARCHIVED", label: text.archived }] as const;

export function WalletsView() {
  const wallets = useWallets();
  const [creating, setCreating] = useState(false);
  const addButton = (
    <Button onClick={() => setCreating(true)} className="max-md:h-11">
      <Plus aria-hidden size={20} strokeWidth={1.5} />
      {text.add}
    </Button>
  );
  return (
    <>
      <PageHeader title={vi.nav.wallets} titleInTopbar actions={wallets.data?.items.length ? addButton : undefined} />
      {wallets.isPending ? (
        <div className="flex flex-col gap-6">
          <SkeletonBlock className="h-32" />
          <Grid>{[1, 2, 3].map((key) => <li key={key}><SkeletonBlock className="h-34" /></li>)}</Grid>
        </div>
      ) : !wallets.data ? (
        <ErrorState message={wallets.error?.message ?? vi.errors.unexpected} onRetry={() => wallets.refetch()} />
      ) : wallets.data.items.length === 0 ? (
        <EmptyState icon={WalletIcon} title={text.empty} description={text.emptyHint} action={addButton} />
      ) : (
        <WalletSections {...wallets.data} />
      )}
      {creating && <WalletFormDialog onClose={() => setCreating(false)} />}
    </>
  );
}

function WalletSections({ items, totalBalance }: WalletList) {
  const [status, setStatus] = useState<Wallet["status"]>("ACTIVE");
  const shown = items.filter((wallet) => wallet.status === status);
  return (
    <div className="flex flex-col gap-6">
      <section aria-label={text.total} className="rounded-2xl border bg-card p-5 shadow-card md:p-6">
        <p className="text-sm text-muted-foreground">{text.total}</p>
        <Money value={totalBalance} className="mt-1 text-3xl font-light md:text-4xl" />
        <p className="mt-1 text-xs text-muted-foreground">{text.totalHint}</p>
      </section>
      <div><SegmentedControl label={text.status} options={STATUSES} value={status} onChange={setStatus} /></div>
      {shown.length > 0 ? (
        <Grid>{shown.map((wallet) => <li key={wallet.id}><WalletCard wallet={wallet} /></li>)}</Grid>
      ) : status === "ARCHIVED" ? (
        <EmptyState icon={Archive} title={text.emptyArchived} description={text.emptyArchivedHint} />
      ) : (
        <EmptyState icon={WalletIcon} title={text.empty} description={text.emptyHint} />
      )}
    </div>
  );
}

function Grid({ children }: { children: React.ReactNode }) {
  return <ul className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3">{children}</ul>;
}
