"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { Controller, useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { DatePicker } from "@/components/common/date-picker";
import { FormAlert, FormField } from "@/components/common/form-field";
import { Money } from "@/components/common/money";
import { MoneyInput } from "@/components/common/money-input";
import { WalletSelect } from "@/components/common/wallet-select";
import { Button } from "@/components/ui/button";
import { Dialog, DialogActions } from "@/components/ui/dialog";
import { Textarea } from "@/components/ui/textarea";
import { useContribute } from "@/features/goals/queries";
import { contributionSchema, type ContributionValues } from "@/features/goals/schemas";
import type { ContributionDirection, Goal } from "@/features/goals/types";
import type { Wallet } from "@/features/wallets/types";
import { todayInVietnam } from "@/lib/date";
import { showApiError } from "@/lib/form-errors";
import { addMoney, parseMoneyInput, subtractMoney } from "@/lib/money";
import { vi } from "@/messages/vi";

type ContributionDialogProps = {
  goal: Goal;
  direction: ContributionDirection;
  wallets: Wallet[];
  defaultWalletId?: number | null;
  onClose: () => void;
};

/** Góp hoặc rút; cả hai chỉ là chuyển tiền giữa ví tiết kiệm và một ví khác. */
export function ContributionDialog({ goal, direction, wallets, defaultWalletId, onClose }: ContributionDialogProps) {
  const text = vi.goals.contribution[direction];
  // Một mã cho mỗi lần mở form: mạng chập chờn mà gửi lại thì backend không ghi hai lần
  const [clientRequestId] = useState(() => crypto.randomUUID());
  const others = wallets.filter(({ id, status }) => id !== goal.wallet.id && status === "ACTIVE");
  const initial = others.length === 1 ? others[0].id : others.find(({ id }) => id === defaultWalletId)?.id;
  const form = useForm<ContributionValues>({
    resolver: zodResolver(contributionSchema(direction, goal)),
    defaultValues: { walletId: String(initial ?? ""), amount: "", contributionDate: todayInVietnam(), note: "" },
  });
  const { errors, isSubmitting } = form.formState;
  const contribute = useContribute(goal.id, direction);
  const units = parseMoneyInput(useWatch({ control: form.control, name: "amount" }));
  const after = units === null ? null : (direction === "DEPOSIT" ? addMoney : subtractMoney)(goal.currentAmount, units);

  const submit = form.handleSubmit(async (values) => {
    try {
      const result = await contribute.mutateAsync({ ...values, clientRequestId, walletId: Number(values.walletId), amount: parseMoneyInput(values.amount) ?? "" });
      const justCompleted = goal.status === "IN_PROGRESS" && result.goal.status === "COMPLETED";
      toast.success(justCompleted ? vi.goals.justCompleted(goal.name) : text.done);
      onClose();
    } catch (error) {
      // API gọi ô ví là sourceWalletId hoặc destinationWalletId; form này dùng chung một ô
      showApiError(form, error, { SAVINGS_BALANCE_NEGATIVE: "amount", WALLET_ARCHIVED: "walletId", CONTRIBUTION_WALLET_INVALID: "walletId" });
    }
  });

  return (
    <Dialog title={text.title} description={text.hint} busy={isSubmitting} onClose={onClose}>
      <form method="post" noValidate onSubmit={submit} className="flex flex-col gap-4">
        <FormAlert>{errors.root?.message}</FormAlert>
        <FormField label={vi.transactions.amount} error={errors.amount?.message}>
          {(control) => <Controller control={form.control} name="amount" render={({ field }) => <MoneyInput {...control} {...field} />} />}
        </FormField>
        <dl className="flex flex-col gap-2 rounded-lg border bg-surface px-3 py-2 text-sm">
          <div className="flex justify-between gap-4">
            <dt className="text-muted-foreground">{vi.goals.current}</dt>
            <dd><Money value={goal.currentAmount} /></dd>
          </div>
          <div className="flex justify-between gap-4">
            <dt className="text-muted-foreground">{vi.goals.after}</dt>
            <dd aria-live="polite" className="font-medium">{after === null ? "—" : <Money value={after} className={after.startsWith("-") ? "text-expense" : undefined} />}</dd>
          </div>
        </dl>
        <FormField label={text.wallet} hint={others.length === 0 ? vi.goals.noOtherWallet : undefined} error={errors.walletId?.message}>
          {(control) => <WalletSelect {...control} {...form.register("walletId")} wallets={others} className="max-md:h-11" />}
        </FormField>
        <FormField label={vi.transactions.date} error={errors.contributionDate?.message}>
          {(control) => (
            <Controller control={form.control} name="contributionDate" render={({ field }) => (
              <DatePicker {...control} {...field} label={vi.transactions.date} />
            )} />
          )}
        </FormField>
        <FormField label={vi.transactions.note} error={errors.note?.message}>
          {(control) => <Textarea {...control} {...form.register("note")} />}
        </FormField>
        <DialogActions>
          <Button variant="secondary" disabled={isSubmitting} onClick={onClose}>{vi.common.cancel}</Button>
          <Button type="submit" loading={isSubmitting}>{vi.common.save}</Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
