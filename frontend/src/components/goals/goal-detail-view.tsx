"use client";

import { Ban, Check, ChevronLeft, ChevronRight, Minus, Pencil, Plus, RotateCcw, Trash2 } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { toast } from "sonner";
import { ActionMenu, type MenuAction } from "@/components/common/action-menu";
import { ConfirmDialog } from "@/components/common/confirm-dialog";
import { ErrorState, SkeletonBlock } from "@/components/common/states";
import { PageHeader } from "@/components/layout/page-header";
import { Button, buttonVariants } from "@/components/ui/button";
import { useCompleteGoal, useDeleteGoal, useGoal, useUpdateGoal } from "@/features/goals/queries";
import type { ContributionDirection, Goal } from "@/features/goals/types";
import { useFormats } from "@/features/settings/formats";
import { useSettings } from "@/features/settings/queries";
import { useWallets } from "@/features/wallets/queries";
import { ApiError } from "@/lib/api-client";
import { formatDate } from "@/lib/date";
import { isZero } from "@/lib/money";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";
import { ContributionDialog } from "./contribution-dialog";
import { ContributionHistory } from "./contribution-history";
import { GoalFormDialog } from "./goal-form-dialog";
import { GoalProgress, GoalStatusBadge } from "./goal-progress";

const text = vi.goals;

export function GoalDetailView({ id }: { id: number }) {
  const { data: goal, error, isPending, refetch } = useGoal(id);
  const missing = error instanceof ApiError && error.status === 404;
  return (
    <>
      <Link href="/goals" className={cn(buttonVariants({ variant: "link" }), "mb-2 h-11 px-0")}>
        <ChevronLeft aria-hidden size={16} strokeWidth={1.5} />
        {text.back}
      </Link>
      {goal && !missing ? <Detail goal={goal} /> : (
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

function Detail({ goal }: { goal: Goal }) {
  const router = useRouter();
  const { dateFormat } = useFormats();
  const [open, setOpen] = useState<"edit" | "delete" | ContributionDirection | null>(null);
  const close = () => setOpen(null);
  const wallets = useWallets();
  const settings = useSettings();
  const update = useUpdateGoal(goal.id);
  const complete = useCompleteGoal();
  const remove = useDeleteGoal();
  const { status, wallet } = goal;

  const showError = (error: Error) => toast.error(error.message);
  const setStatus = (next: "IN_PROGRESS" | "CANCELLED", done: string) => () => {
    const { name, description, targetAmount, startDate, targetDate, version } = goal;
    update.mutateAsync({ name, description: description ?? "", targetAmount, startDate, targetDate, version, status: next })
      .then(() => toast.success(done), showError);
  };
  const actions: MenuAction[] = [{ label: vi.common.edit, icon: Pencil, onSelect: () => setOpen("edit") }];
  if (status === "IN_PROGRESS") actions.push({ label: text.complete, icon: Check, onSelect: () => complete.mutateAsync(goal.id).then(() => toast.success(text.completedDone), showError) });
  else actions.push({ label: text.reopen, icon: RotateCcw, onSelect: setStatus("IN_PROGRESS", text.reopened) });
  if (status !== "CANCELLED") actions.push({ label: text.cancel, icon: Ban, onSelect: setStatus("CANCELLED", text.cancelledDone) });
  actions.push({ label: vi.common.delete, icon: Trash2, danger: true, onSelect: () => setOpen("delete") });

  const locked = status === "CANCELLED" ? text.lockedCancelled : wallet.status === "ARCHIVED" ? text.lockedArchived : null;
  const facts: [label: string, value: React.ReactNode][] = [
    [text.wallet, (
      <Link key="wallet" href={`/wallets/${wallet.id}`} className="inline-flex max-w-full items-center gap-1 text-accent-text hover:underline max-md:min-h-11">
        <span className="truncate">{wallet.status === "ACTIVE" ? wallet.name : vi.transactions.archivedOption(wallet.name)}</span>
        <ChevronRight aria-hidden size={16} strokeWidth={1.5} className="shrink-0" />
      </Link>
    )],
    [text.startDate, formatDate(goal.startDate, dateFormat)],
    [text.targetDate, goal.targetDate ? formatDate(goal.targetDate, dateFormat) : text.notSet],
  ];

  return (
    <div className="flex flex-col gap-6">
      <section className="rounded-2xl border bg-card p-5 shadow-card md:p-6">
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0">
            <h1 className="text-2xl font-semibold tracking-tight wrap-break-word">{goal.name}</h1>
            <div className="mt-1 empty:hidden"><GoalStatusBadge status={status} /></div>
          </div>
          <ActionMenu label={vi.common.actionsFor(goal.name)} actions={actions} className="-mt-1 -mr-2 shrink-0" />
        </div>
        {goal.description && <p className="mt-3 text-sm wrap-break-word whitespace-pre-line">{goal.description}</p>}
        <div className="mt-5"><GoalProgress goal={goal} large /></div>
        <dl className="mt-5 grid gap-x-6 gap-y-3 border-t pt-5 text-sm sm:grid-cols-3">
          {facts.map(([label, value]) => (
            <div key={label} className="min-w-0 max-sm:flex max-sm:items-center max-sm:justify-between max-sm:gap-4">
              <dt className="shrink-0 text-muted-foreground">{label}</dt>
              <dd className="min-w-0 tabular-nums sm:mt-0.5">{value}</dd>
            </div>
          ))}
        </dl>
        {locked ? <p className="mt-5 text-sm text-muted-foreground">{locked}</p> : (
          <div className="mt-5 flex gap-2 max-md:*:h-11 max-sm:*:flex-1">
            <Button variant="accent" onClick={() => setOpen("DEPOSIT")}>
              <Plus aria-hidden size={20} strokeWidth={1.5} />
              {text.contribution.DEPOSIT.title}
            </Button>
            <Button variant="secondary" disabled={isZero(goal.currentAmount)} onClick={() => setOpen("WITHDRAWAL")}>
              <Minus aria-hidden size={20} strokeWidth={1.5} />
              {text.contribution.WITHDRAWAL.title}
            </Button>
          </div>
        )}
      </section>
      <ContributionHistory goalId={goal.id} />

      {open === "edit" && <GoalFormDialog goal={goal} onClose={close} />}
      {(open === "DEPOSIT" || open === "WITHDRAWAL") && (
        <ContributionDialog
          goal={goal}
          direction={open}
          wallets={wallets.data?.items ?? []}
          defaultWalletId={settings.data?.defaultWalletId}
          onClose={close}
        />
      )}
      {open === "delete" && (
        <ConfirmDialog
          title={text.deleteTitle(goal.name)}
          description={text.deleteHint}
          onConfirm={async () => {
            await remove.mutateAsync(goal.id);
            toast.success(text.deleted);
            router.replace("/goals");
          }}
          onClose={close}
        />
      )}
    </div>
  );
}
