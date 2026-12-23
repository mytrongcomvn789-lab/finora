"use client";

import { Plus, Repeat } from "lucide-react";
import { useState } from "react";
import { EmptyState, ErrorState, SkeletonBlock } from "@/components/common/states";
import { PageHeader } from "@/components/layout/page-header";
import { Button } from "@/components/ui/button";
import { useRecurringRules } from "@/features/recurring/queries";
import type { RecurringRule } from "@/features/recurring/types";
import { vi } from "@/messages/vi";
import { PendingExecutions } from "./pending-executions";
import { RecurringFormDialog } from "./recurring-form-dialog";
import { RecurringRuleRow } from "./recurring-rule-row";

const text = vi.recurring;

export function RecurringView() {
  const rules = useRecurringRules();
  const [creating, setCreating] = useState(false);
  const addButton = (
    <Button onClick={() => setCreating(true)} className="max-md:h-11">
      <Plus aria-hidden size={20} strokeWidth={1.5} />
      {text.add}
    </Button>
  );
  return (
    <>
      <PageHeader title={vi.nav.recurring} titleInTopbar actions={rules.data?.length ? addButton : undefined} />
      {rules.isPending ? (
        <div className="flex flex-col gap-3">{[1, 2, 3].map((key) => <SkeletonBlock key={key} className="h-22" />)}</div>
      ) : !rules.data ? (
        <ErrorState message={rules.error?.message ?? vi.errors.unexpected} onRetry={() => rules.refetch()} />
      ) : rules.data.length === 0 ? (
        <EmptyState icon={Repeat} title={text.empty} description={text.emptyHint} action={addButton} />
      ) : (
        <Sections rules={rules.data} />
      )}
      {creating && <RecurringFormDialog onClose={() => setCreating(false)} />}
    </>
  );
}

function Sections({ rules }: { rules: RecurringRule[] }) {
  const current = rules.filter(({ status }) => status !== "ENDED");
  const ended = rules.filter(({ status }) => status === "ENDED");
  return (
    <div className="flex flex-col gap-6">
      <PendingExecutions rules={rules} />
      {current.length > 0 ? <Rows rules={current} /> : <EmptyState icon={Repeat} title={text.noneCurrent} description={text.noneCurrentHint} />}
      {ended.length > 0 && (
        <details>
          <summary className="flex h-11 w-fit cursor-pointer items-center text-sm font-medium text-muted-foreground hover:text-foreground">{text.endedCount(ended.length)}</summary>
          <div className="mt-2"><Rows rules={ended} /></div>
        </details>
      )}
    </div>
  );
}

function Rows({ rules }: { rules: RecurringRule[] }) {
  return <ul className="flex flex-col gap-3">{rules.map((rule) => <RecurringRuleRow key={rule.id} rule={rule} />)}</ul>;
}
