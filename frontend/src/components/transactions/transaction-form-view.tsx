"use client";

import { Wallet as WalletIcon } from "lucide-react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { EmptyState, ErrorState, SkeletonBlock } from "@/components/common/states";
import { buttonVariants } from "@/components/ui/button";
import { useCategories } from "@/features/categories/queries";
import { useSettings } from "@/features/settings/queries";
import { returnPath } from "@/features/transactions/filters";
import { useTransaction } from "@/features/transactions/queries";
import type { Transaction } from "@/features/transactions/types";
import { useWallets } from "@/features/wallets/queries";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";
import { TransactionForm } from "./transaction-form";

const text = vi.transactions;
const toWallets = (label: string) => <Link href="/wallets" className={cn(buttonVariants(), "max-md:h-11")}>{label}</Link>;

export function NewTransactionView() {
  return <FormLoader />;
}

export function EditTransactionView({ id }: { id: number }) {
  const { data, error, isPending, refetch } = useTransaction(id);
  if (isPending) return <FormSkeleton />;
  if (!data) return <ErrorState message={error?.message ?? vi.errors.unexpected} onRetry={() => refetch()} />;
  if (data.isOpeningBalance) return <EmptyState icon={WalletIcon} title={data.displayTitle} description={text.openingBalanceManaged} action={toWallets(text.goToWallets)} />;
  return <FormLoader transaction={data} />;
}

/** Chờ đủ dữ liệu rồi mới mở form, vì giá trị ban đầu chỉ đọc một lần. */
function FormLoader({ transaction }: { transaction?: Transaction }) {
  const router = useRouter();
  const returnTo = returnPath(useSearchParams().get("returnTo"));
  const wallets = useWallets();
  const categories = useCategories();
  const settings = useSettings();

  if (wallets.isPending || categories.isPending || settings.isPending) return <FormSkeleton />;
  if (!wallets.data || !categories.data) {
    const failed = wallets.data ? categories : wallets;
    return <ErrorState message={failed.error?.message ?? vi.errors.unexpected} onRetry={() => failed.refetch()} />;
  }
  const active = wallets.data.items.filter(({ status }) => status === "ACTIVE");
  if (!transaction && active.length === 0) return <EmptyState icon={WalletIcon} title={text.noWallets} description={text.noWalletsHint} action={toWallets(text.goToWallets)} />;
  return (
    <TransactionForm
      transaction={transaction}
      wallets={wallets.data.items}
      categories={categories.data}
      // Chưa chọn ví mặc định mà chỉ có một ví thì chọn luôn ví đó
      defaultWalletId={settings.data?.defaultWalletId ?? (active.length === 1 ? active[0].id : null)}
      onDone={() => router.push(returnTo)}
    />
  );
}

export function FormSkeleton() {
  return (
    <div className="grid items-start gap-6 lg:grid-cols-[minmax(0,1fr)_20rem]">
      <SkeletonBlock className="h-140" />
      <SkeletonBlock className="h-24" />
    </div>
  );
}
