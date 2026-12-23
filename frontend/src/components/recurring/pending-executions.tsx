"use client";

import { useState } from "react";
import { toast } from "sonner";
import { FormAlert, FormField } from "@/components/common/form-field";
import { MoneyInput } from "@/components/common/money-input";
import { ErrorState, SkeletonBlock } from "@/components/common/states";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { useConfirmExecution, usePendingExecutions, useSkipExecution } from "@/features/recurring/queries";
import type { Execution, RecurringRule } from "@/features/recurring/types";
import { useFormats } from "@/features/settings/formats";
import { ApiError } from "@/lib/api-client";
import { formatDate, formatRelativeDate } from "@/lib/date";
import { parseMoneyInput } from "@/lib/money";
import { amountProblem } from "@/lib/money-validation";
import { vi } from "@/messages/vi";
import { RuleIcon, walletsOf } from "./rule-parts";

const text = vi.recurring;

/** Không hiện gì khi không có kỳ nào đang chờ. */
export function PendingExecutions({ rules }: { rules: RecurringRule[] }) {
  const { items, isPending, error, retry } = usePendingExecutions(rules);
  if (items.length === 0 && !isPending && !error) return null;
  return (
    <Card title={text.pending} description={text.pendingHint}>
      <div className="flex flex-col gap-4">
        {error && <ErrorState message={error.message} onRetry={retry} />}
        {items.length > 0 && (
          <ul className="flex flex-col gap-4 divide-y *:not-last:pb-4">
            {items.map(({ rule, execution }) => <li key={execution.id}><PendingExecutionCard rule={rule} execution={execution} /></li>)}
          </ul>
        )}
        {isPending && <SkeletonBlock className="h-28" />}
      </div>
    </Card>
  );
}

export function PendingExecutionCard({ rule, execution }: { rule: RecurringRule; execution: Execution }) {
  const { dateFormat } = useFormats();
  const [amount, setAmount] = useState(() => parseMoneyInput(execution.amount) ?? "");
  const [invalid, setInvalid] = useState<string>();
  const [refusal, setRefusal] = useState<string>();
  const confirm = useConfirmExecution(rule.id);
  const skip = useSkipExecution(rule.id);
  const busy = confirm.isPending || skip.isPending;
  const date = formatRelativeDate(execution.scheduledDate, dateFormat);

  async function run(action: () => Promise<unknown>, done: string) {
    setRefusal(undefined);
    try {
      await action();
      toast.success(done);
    } catch (error) {
      const message = error instanceof ApiError ? error.message : vi.errors.unexpected;
      // Kỳ đã được xử lý ở nơi khác hoặc vừa hết hạn: thẻ này sắp biến mất nên báo ở ngoài
      if (error instanceof ApiError && error.code === "EXECUTION_NOT_PENDING") toast.error(message);
      else setRefusal(message);
    }
  }

  return (
    <form
      method="post"
      noValidate
      aria-label={text.pendingOf(rule.name, date)}
      onSubmit={(event) => {
        event.preventDefault();
        const problem = amountProblem(amount) ?? undefined;
        setInvalid(problem);
        if (!problem && !busy) void run(() => confirm.mutateAsync({ id: execution.id, amount: parseMoneyInput(amount) ?? "" }), text.confirmed(rule.name));
      }}
      className="flex flex-col gap-3"
    >
      <FormAlert>{refusal}</FormAlert>
      <div className="flex flex-col gap-3 md:flex-row md:items-start md:gap-4">
        <div className="flex min-w-0 flex-1 items-start gap-3">
          <RuleIcon rule={rule} />
          <div className="min-w-0 text-sm">
            <p className="font-medium wrap-break-word">{rule.name}</p>
            <p className="text-muted-foreground wrap-break-word">{date} · {walletsOf(rule)}</p>
            {execution.expiresOn && <p className="text-muted-foreground tabular-nums">{text.confirmBefore(formatDate(execution.expiresOn, dateFormat))}</p>}
          </div>
        </div>
        <div className="md:w-48">
          <FormField label={text.actualAmount[rule.type]} error={invalid}>
            {(control) => <MoneyInput {...control} value={amount} onChange={setAmount} />}
          </FormField>
        </div>
        {/* Ngang hàng với ô nhập, dưới nhãn của ô */}
        <div className="flex gap-2 max-md:*:h-11 max-md:*:flex-1 md:mt-6.5">
          <Button variant="secondary" disabled={busy} loading={skip.isPending} onClick={() => void run(() => skip.mutateAsync(execution.id), text.skipped)}>{text.skip}</Button>
          <Button type="submit" disabled={busy} loading={confirm.isPending}>{text.confirm}</Button>
        </div>
      </div>
    </form>
  );
}
