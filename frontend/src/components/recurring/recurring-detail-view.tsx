"use client";

import { ChevronLeft } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { ActionMenu } from "@/components/common/action-menu";
import { ErrorState, SkeletonBlock } from "@/components/common/states";
import { PageHeader } from "@/components/layout/page-header";
import { buttonVariants } from "@/components/ui/button";
import { useRecurringRule } from "@/features/recurring/queries";
import { describeSchedule } from "@/features/recurring/schedule";
import type { RecurringRule } from "@/features/recurring/types";
import { useFormats } from "@/features/settings/formats";
import { ApiError } from "@/lib/api-client";
import { formatDate, formatRelativeDate } from "@/lib/date";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";
import { ExecutionHistory } from "./execution-history";
import { PendingExecutions } from "./pending-executions";
import { categoryOf, RuleAmount, RuleIcon, RuleStatusBadge, walletsOf } from "./rule-parts";
import { useRuleActions } from "./use-rule-actions";

const text = vi.recurring;

export function RecurringDetailView({ id }: { id: number }) {
  const { data: rule, error, isPending, refetch } = useRecurringRule(id);
  const missing = error instanceof ApiError && error.status === 404;
  return (
    <>
      <Link href="/recurring" className={cn(buttonVariants({ variant: "link" }), "mb-2 h-11 px-0")}>
        <ChevronLeft aria-hidden size={16} strokeWidth={1.5} />
        {text.back}
      </Link>
      {rule && !missing ? <Detail rule={rule} /> : (
        <>
          <PageHeader title={text.detail} />
          {isPending
            ? <div className="flex flex-col gap-6"><SkeletonBlock className="h-72" /><SkeletonBlock className="h-80" /></div>
            : <ErrorState message={error?.message ?? vi.errors.unexpected} onRetry={() => refetch()} />}
        </>
      )}
    </>
  );
}

function Detail({ rule }: { rule: RecurringRule }) {
  const router = useRouter();
  const { dateFormat } = useFormats();
  const { actions, dialog } = useRuleActions(rule, () => router.replace("/recurring"));
  const category = categoryOf(rule);
  const facts: [label: string, value: string][] = [
    [text.nextRunLabel, rule.status === "ACTIVE" && rule.nextRunDate ? formatRelativeDate(rule.nextRunDate, dateFormat) : text.noNextRun],
    [text.frequency, describeSchedule(rule.frequency, rule.startDate)],
    [text.mode, text.modes[rule.mode]],
    [vi.transactions.wallet, walletsOf(rule)],
    ...(category ? [[vi.transactions.category, category] satisfies [string, string]] : []),
    [text.startDate, formatDate(rule.startDate, dateFormat)],
    [text.endDate, rule.endDate ? formatDate(rule.endDate, dateFormat) : text.noEndDate],
  ];
  return (
    <div className="flex flex-col gap-6">
      <section className="rounded-2xl border bg-card p-5 shadow-card md:p-6">
        <div className="flex items-start gap-3">
          <RuleIcon rule={rule} />
          <div className="min-w-0 flex-1">
            <h1 className="text-2xl font-semibold tracking-tight wrap-break-word">{rule.name}</h1>
            <div className="mt-1 empty:hidden"><RuleStatusBadge status={rule.status} /></div>
          </div>
          <ActionMenu label={vi.common.actionsFor(rule.name)} actions={actions} className="-mt-1 -mr-2 shrink-0" />
        </div>
        <p className="mt-4"><RuleAmount rule={rule} className="text-2xl" /></p>
        {rule.note && <p className="mt-3 text-sm wrap-break-word whitespace-pre-line">{rule.note}</p>}
        <dl className="mt-5 grid gap-x-6 gap-y-3 border-t pt-5 text-sm sm:grid-cols-2 lg:grid-cols-4">
          {facts.map(([label, value]) => (
            <div key={label} className="min-w-0 max-sm:flex max-sm:justify-between max-sm:gap-4">
              <dt className="shrink-0 text-muted-foreground">{label}</dt>
              <dd className="min-w-0 wrap-break-word tabular-nums max-sm:text-right sm:mt-0.5">{value}</dd>
            </div>
          ))}
        </dl>
      </section>
      <PendingExecutions rules={[rule]} />
      <ExecutionHistory ruleId={rule.id} />
      {dialog}
    </div>
  );
}
