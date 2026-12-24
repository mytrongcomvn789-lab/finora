"use client";

import { ArrowDownLeft, ArrowUpRight, Flag, Receipt, WalletCards } from "lucide-react";
import dynamic from "next/dynamic";
import { KpiCard } from "@/components/common/kpi-card";
import { Money } from "@/components/common/money";
import { Pagination } from "@/components/common/pagination";
import { EmptyState, SkeletonBlock } from "@/components/common/states";
import { Card } from "@/components/ui/card";
import type { ReportFilters } from "@/features/reports/filters";
import { useWalletMovements } from "@/features/reports/queries";
import type { WalletEntry, WalletReport as Report } from "@/features/reports/types";
import { useFormats } from "@/features/settings/formats";
import { TRANSACTION_TYPES } from "@/features/transactions/filters";
import { formatDate, formatRange } from "@/lib/date";
import { isZero } from "@/lib/money";
import { usePageInRange } from "@/lib/use-page-in-range";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";
import { ReportResult } from "./report-result";

const text = vi.reports;
const WalletBalanceChart = dynamic(() => import("@/components/charts/wallet-balance-chart").then((module) => module.WalletBalanceChart), {
  ssr: false,
  loading: () => <SkeletonBlock className="h-64" />,
});

export function WalletReport({ filters, onPageChange }: { filters: ReportFilters; onPageChange: (page: number) => void }) {
  const report = useWalletMovements(filters);
  const { dateFormat } = useFormats();
  usePageInRange(report.isPlaceholderData ? undefined : report.data?.entries, filters.page ?? 0, onPageChange);
  return (
    <ReportResult report={report}>
      {({ from, to, openingBalance, closingBalance, totalIn, totalOut, byType, balanceSeries, entries }) => (
        <>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 md:gap-6 xl:grid-cols-4">
            <KpiCard label={text.opening} value={openingBalance} hint={formatDate(from, dateFormat)} icon={Flag} />
            <KpiCard label={text.totalIn} value={totalIn} hint={text.movementHint} icon={ArrowDownLeft} />
            <KpiCard label={text.totalOut} value={totalOut} hint={text.movementHint} icon={ArrowUpRight} />
            <KpiCard label={text.closing} value={closingBalance} hint={formatDate(to, dateFormat)} icon={WalletCards} />
          </div>
          <div className="grid grid-cols-1 items-start gap-4 md:gap-6 xl:grid-cols-3">
            <Card title={vi.charts.walletBalance} description={formatRange(from, to, dateFormat)} className="min-w-0 xl:col-span-2 xl:only:col-span-3"><WalletBalanceChart days={balanceSeries} /></Card>
            <ByType byType={byType} />
          </div>
          <Card title={text.movements} className="min-w-0">
            {entries.totalElements === 0
              ? <EmptyState bare icon={Receipt} title={text.noMovements} description={text.emptyHint} />
              : <><EntryTable entries={entries.items} /><Pagination page={entries} onChange={onPageChange} /></>}
          </Card>
        </>
      )}
    </ReportResult>
  );
}

function ByType({ byType }: Pick<Report, "byType">) {
  const types = TRANSACTION_TYPES.filter((type) => !isZero(byType[type] ?? "0"));
  if (types.length === 0) return null;
  return (
    <Card title={text.byType} className="min-w-0">
      <dl className="divide-y text-sm">
        {types.map((type) => (
          <div key={type} className="flex min-h-11 items-center justify-between gap-3">
            <dt>{vi.transactions.types[type]}</dt>
            <dd><Money value={byType[type] ?? "0"} sign="always" className="font-medium" /></dd>
          </div>
        ))}
      </dl>
    </Card>
  );
}

/** Dưới `md`: loại và ngày nằm dưới tên, số dư nằm dưới số tiền. */
const WIDE = "max-md:hidden";

function EntryTable({ entries }: { entries: WalletEntry[] }) {
  const { dateFormat } = useFormats();
  return (
    <table className="w-full text-sm md:table-fixed">
      <caption className="sr-only">{text.movements}</caption>
      <thead className="border-b text-xs tracking-wide text-muted-foreground uppercase max-md:sr-only">
        <tr>
          <th scope="col" className={cn("w-28 py-2 pr-4 text-left font-medium", WIDE)}>{vi.charts.day}</th>
          <th scope="col" className="py-2 pr-4 text-left font-medium">{vi.nav.transactions}</th>
          <th scope="col" className={cn("w-32 py-2 pr-4 text-left font-medium", WIDE)}>{text.type}</th>
          <th scope="col" className="w-44 py-2 text-right font-medium">{vi.transactions.amount}</th>
          <th scope="col" className={cn("w-44 py-2 pl-4 text-right font-medium", WIDE)}>{text.balanceAfter}</th>
        </tr>
      </thead>
      <tbody className="divide-y">
        {entries.map(({ transactionId, date, type, displayTitle, amount, balanceAfter }) => (
          <tr key={transactionId}>
            <td className={cn("h-11 pr-4 text-muted-foreground tabular-nums", WIDE)}>{formatDate(date, dateFormat)}</td>
            <td className="py-2.5 pr-3 wrap-break-word max-md:w-full max-md:max-w-0 md:pr-4">
              <span className="line-clamp-2 font-medium">{displayTitle}</span>
              <span className="text-xs text-muted-foreground md:hidden">{vi.transactions.types[type]} · {formatDate(date, dateFormat)}</span>
            </td>
            <td className={cn("pr-4 text-muted-foreground", WIDE)}>{vi.transactions.types[type]}</td>
            <td className="py-2.5 text-right whitespace-nowrap">
              <Money value={amount} sign="always" className="font-medium" />
              <span className="block text-xs text-muted-foreground md:hidden">{vi.charts.remaining} <Money value={balanceAfter} /></span>
            </td>
            <td className={cn("pl-4 text-right", WIDE)}><Money value={balanceAfter} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
