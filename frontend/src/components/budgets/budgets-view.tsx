"use client";

import { ChartPie, Plus } from "lucide-react";
import { useState } from "react";
import { EmptyState, ErrorState, SkeletonBlock } from "@/components/common/states";
import { PageHeader } from "@/components/layout/page-header";
import { Button } from "@/components/ui/button";
import { statusOf } from "@/features/budgets/period";
import { useBudgets } from "@/features/budgets/queries";
import type { Budget } from "@/features/budgets/types";
import { vi } from "@/messages/vi";
import { BudgetCard } from "./budget-card";
import { BudgetFormDialog } from "./budget-form-dialog";

const text = vi.budgets;

export function BudgetsView() {
  const budgets = useBudgets();
  const [creating, setCreating] = useState(false);
  const addButton = (
    <Button onClick={() => setCreating(true)} className="max-md:h-11">
      <Plus aria-hidden size={20} strokeWidth={1.5} />
      {text.add}
    </Button>
  );
  return (
    <>
      <PageHeader title={vi.nav.budgets} titleInTopbar actions={budgets.data?.length ? addButton : undefined} />
      {budgets.isPending ? (
        <Grid>{[1, 2, 3].map((key) => <li key={key}><SkeletonBlock className="h-58" /></li>)}</Grid>
      ) : !budgets.data ? (
        <ErrorState message={budgets.error?.message ?? vi.errors.unexpected} onRetry={() => budgets.refetch()} />
      ) : budgets.data.length === 0 ? (
        <EmptyState icon={ChartPie} title={text.empty} description={text.emptyHint} action={addButton} />
      ) : (
        <BudgetSections budgets={budgets.data} />
      )}
      {creating && <BudgetFormDialog onClose={() => setCreating(false)} />}
    </>
  );
}

function BudgetSections({ budgets }: { budgets: Budget[] }) {
  const withStatus = (status: ReturnType<typeof statusOf>) => budgets.filter((budget) => statusOf(budget) === status);
  const upcoming = withStatus("UPCOMING");
  const ended = withStatus("ENDED");
  const current = withStatus("CURRENT");
  return (
    <div className="flex flex-col gap-6">
      {current.length > 0
        ? <Cards budgets={current} />
        : <EmptyState icon={ChartPie} title={text.noCurrent} description={text.noCurrentHint} />}
      {upcoming.length > 0 && (
        <section aria-label={text.upcoming}>
          <h2 className="mb-3 text-sm font-medium text-muted-foreground">{text.upcoming}</h2>
          <Cards budgets={upcoming} />
        </section>
      )}
      {ended.length > 0 && (
        <details>
          <summary className="flex h-11 w-fit cursor-pointer items-center text-sm font-medium text-muted-foreground hover:text-foreground">{text.ended(ended.length)}</summary>
          <div className="mt-2"><Cards budgets={ended} /></div>
        </details>
      )}
    </div>
  );
}

function Cards({ budgets }: { budgets: Budget[] }) {
  return <Grid>{budgets.map((budget) => <li key={budget.id}><BudgetCard budget={budget} /></li>)}</Grid>;
}

function Grid({ children }: { children: React.ReactNode }) {
  return <ul className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3">{children}</ul>;
}
