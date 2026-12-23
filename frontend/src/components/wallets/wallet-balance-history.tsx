"use client";

import dynamic from "next/dynamic";
import { ErrorState, SkeletonBlock } from "@/components/common/states";
import { Card } from "@/components/ui/card";
import { useWalletReport } from "@/features/reports/queries";
import { addDays, todayInVietnam } from "@/lib/date";
import { isZero } from "@/lib/money";
import { vi } from "@/messages/vi";

const DAYS = 30;
const loading = () => <SkeletonBlock className="h-64" />;
const WalletBalanceChart = dynamic(() => import("@/components/charts/wallet-balance-chart").then((module) => module.WalletBalanceChart), { ssr: false, loading });

/** Số dư ví 30 ngày gần nhất, tính cả hôm nay. Ví không có tiền suốt thời gian đó thì không có gì để vẽ. */
export function WalletBalanceHistory({ walletId }: { walletId: number }) {
  const today = todayInVietnam();
  const { data, error, isPending, refetch } = useWalletReport({ walletId, from: addDays(today, 1 - DAYS), to: today });
  if (data?.balanceSeries.every(({ balance }) => isZero(balance))) return null;
  return (
    <Card title={vi.charts.walletBalance} description={vi.charts.walletBalanceHint(DAYS)} className="min-w-0">
      {isPending ? loading() : data
        ? <WalletBalanceChart days={data.balanceSeries} />
        : <ErrorState message={error?.message ?? vi.errors.unexpected} onRetry={() => refetch()} />}
    </Card>
  );
}
