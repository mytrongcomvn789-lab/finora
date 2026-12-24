"use client";

import { Wallet as WalletIcon } from "lucide-react";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useCallback, useMemo } from "react";
import { SegmentedControl } from "@/components/common/segmented-control";
import { EmptyState, ErrorState } from "@/components/common/states";
import { buttonVariants } from "@/components/ui/button";
import { parseReport, REPORT_TABS, reportSearch, type ReportFilters as Filters } from "@/features/reports/filters";
import { useSettings } from "@/features/settings/queries";
import { useWallets } from "@/features/wallets/queries";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";
import { CategoryReport } from "./category-report";
import { ExportMenu } from "./export-menu";
import { CashFlowReport, IncomeExpenseReport } from "./flow-reports";
import { ReportFilters } from "./report-filters";
import { LoadingReport } from "./report-result";
import { WalletReport } from "./wallet-report";

const text = vi.reports;
const TABS = REPORT_TABS.map((value) => ({ value, label: text.tabs[value] }));

export function ReportsView() {
  const wallets = useWallets();
  const settings = useSettings();
  if (wallets.isPending || settings.isPending) return <LoadingReport />;
  if (!wallets.data) return <ErrorState message={wallets.error?.message ?? vi.errors.unexpected} onRetry={() => wallets.refetch()} />;
  const { items } = wallets.data;
  if (items.length === 0) {
    return (
      <EmptyState
        icon={WalletIcon}
        title={vi.transactions.noWallets}
        description={text.noWalletsHint}
        action={<Link href="/wallets" className={cn(buttonVariants(), "max-md:h-11")}>{vi.transactions.goToWallets}</Link>}
      />
    );
  }
  const firstWallet = settings.data?.defaultWalletId ?? (items.find(({ status }) => status === "ACTIVE") ?? items[0]).id;
  return <Reports firstWallet={firstWallet} />;
}

/** Tab và bộ lọc nằm trên thanh địa chỉ, nên tải lại, quay lại hay gửi liên kết đều giữ nguyên. */
function Reports({ firstWallet }: { firstWallet: number }) {
  const search = useSearchParams().toString();
  const filters = useMemo(() => {
    const parsed = parseReport(new URLSearchParams(search));
    // Báo cáo ví luôn cần một ví
    return parsed.tab === "wallet" ? { ...parsed, walletId: parsed.walletId ?? firstWallet } : parsed;
  }, [search, firstWallet]);

  const change = useCallback((changes: Partial<Filters>) => {
    const current = parseReport(new URLSearchParams(window.location.search));
    window.history.replaceState(null, "", `/reports${reportSearch({ ...current, page: undefined, ...changes })}`);
  }, []);
  const changePage = useCallback((page: number) => change({ page: page || undefined }), [change]);

  return (
    <div className="flex flex-col gap-4 md:gap-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="max-w-full overflow-x-auto"><SegmentedControl label={text.report} options={TABS} value={filters.tab} onChange={(tab) => change({ tab })} /></div>
        <ExportMenu filters={filters} />
      </div>
      <ReportFilters filters={filters} onChange={change} />
      {filters.tab === "income-expense" && <IncomeExpenseReport filters={filters} />}
      {filters.tab === "category" && <CategoryReport filters={filters} />}
      {filters.tab === "cash-flow" && <CashFlowReport filters={filters} />}
      {filters.tab === "wallet" && <WalletReport filters={filters} onPageChange={changePage} />}
    </div>
  );
}
