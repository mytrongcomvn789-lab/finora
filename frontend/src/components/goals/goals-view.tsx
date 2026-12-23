"use client";

import { PiggyBank, Plus } from "lucide-react";
import { useState } from "react";
import { EmptyState, ErrorState, SkeletonBlock } from "@/components/common/states";
import { PageHeader } from "@/components/layout/page-header";
import { Button } from "@/components/ui/button";
import { useGoals } from "@/features/goals/queries";
import type { Goal, GoalStatus } from "@/features/goals/types";
import { vi } from "@/messages/vi";
import { GoalCard } from "./goal-card";
import { GoalFormDialog } from "./goal-form-dialog";

const text = vi.goals;

export function GoalsView() {
  const goals = useGoals();
  const [creating, setCreating] = useState(false);
  const addButton = (
    <Button onClick={() => setCreating(true)} className="max-md:h-11">
      <Plus aria-hidden size={20} strokeWidth={1.5} />
      {text.add}
    </Button>
  );
  return (
    <>
      <PageHeader title={vi.nav.goals} titleInTopbar actions={goals.data?.length ? addButton : undefined} />
      {goals.isPending ? (
        <Grid>{[1, 2, 3].map((key) => <li key={key}><SkeletonBlock className="h-58" /></li>)}</Grid>
      ) : !goals.data ? (
        <ErrorState message={goals.error?.message ?? vi.errors.unexpected} onRetry={() => goals.refetch()} />
      ) : goals.data.length === 0 ? (
        <EmptyState icon={PiggyBank} title={text.empty} description={text.emptyHint} action={addButton} />
      ) : (
        <GoalSections goals={goals.data} />
      )}
      {creating && <GoalFormDialog onClose={() => setCreating(false)} />}
    </>
  );
}

function GoalSections({ goals }: { goals: Goal[] }) {
  const withStatus = (status: GoalStatus) => goals.filter((goal) => goal.status === status);
  const inProgress = withStatus("IN_PROGRESS");
  const completed = withStatus("COMPLETED");
  const cancelled = withStatus("CANCELLED");
  return (
    <div className="flex flex-col gap-6">
      {inProgress.length > 0
        ? <Cards goals={inProgress} />
        : <EmptyState icon={PiggyBank} title={text.noneInProgress} description={text.noneInProgressHint} />}
      {completed.length > 0 && (
        <section aria-label={text.statuses.COMPLETED}>
          <h2 className="mb-3 text-sm font-medium text-muted-foreground">{text.statuses.COMPLETED}</h2>
          <Cards goals={completed} />
        </section>
      )}
      {cancelled.length > 0 && (
        <details>
          <summary className="flex h-11 w-fit cursor-pointer items-center text-sm font-medium text-muted-foreground hover:text-foreground">{text.cancelledCount(cancelled.length)}</summary>
          <div className="mt-2"><Cards goals={cancelled} /></div>
        </details>
      )}
    </div>
  );
}

function Cards({ goals }: { goals: Goal[] }) {
  return <Grid>{goals.map((goal) => <li key={goal.id}><GoalCard goal={goal} /></li>)}</Grid>;
}

function Grid({ children }: { children: React.ReactNode }) {
  return <ul className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3">{children}</ul>;
}
