"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { Controller, useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { FormAlert, FormField } from "@/components/common/form-field";
import { Money } from "@/components/common/money";
import { MoneyInput } from "@/components/common/money-input";
import { Button } from "@/components/ui/button";
import { Dialog, DialogActions } from "@/components/ui/dialog";
import { Textarea } from "@/components/ui/textarea";
import { useAdjustBalance } from "@/features/wallets/queries";
import { adjustmentSchema, type AdjustmentValues } from "@/features/wallets/schemas";
import type { Wallet } from "@/features/wallets/types";
import { showApiError } from "@/lib/form-errors";
import { parseMoneyInput, subtractMoney } from "@/lib/money";
import { vi } from "@/messages/vi";

const text = vi.wallets;

export function AdjustBalanceDialog({ wallet, onClose }: { wallet: Wallet; onClose: () => void }) {
  // Một mã cho mỗi lần mở form: mạng chập chờn mà gửi lại thì backend không ghi hai lần
  const [clientRequestId] = useState(() => crypto.randomUUID());
  const form = useForm<AdjustmentValues>({ resolver: zodResolver(adjustmentSchema(wallet.type)), defaultValues: { actualBalance: "", note: "" } });
  const { errors, isSubmitting } = form.formState;
  const adjust = useAdjustBalance(wallet.id);
  const actual = parseMoneyInput(useWatch({ control: form.control, name: "actualBalance" }));
  const difference = actual === null ? null : subtractMoney(actual, wallet.currentBalance);

  const submit = form.handleSubmit(async ({ actualBalance, note }) => {
    try {
      await adjust.mutateAsync({ clientRequestId, actualBalance: parseMoneyInput(actualBalance) ?? "", note });
      toast.success(text.adjusted);
      onClose();
    } catch (error) {
      showApiError(form, error, { SAVINGS_BALANCE_NEGATIVE: "actualBalance", ADJUSTMENT_NO_DIFFERENCE: "actualBalance" });
    }
  });

  return (
    <Dialog title={text.adjust} description={text.adjustHint} busy={isSubmitting} onClose={onClose}>
      <form method="post" noValidate onSubmit={submit} className="flex flex-col gap-4">
        <FormAlert>{errors.root?.message}</FormAlert>
        <FormField label={text.actualBalance} error={errors.actualBalance?.message}>
          {(control) => <Controller control={form.control} name="actualBalance" render={({ field }) => <MoneyInput {...control} {...field} allowNegative={wallet.type !== "SAVINGS"} />} />}
        </FormField>
        <dl className="flex flex-col gap-2 rounded-lg border bg-surface px-3 py-2 text-sm">
          <div className="flex justify-between gap-4">
            <dt className="text-muted-foreground">{text.balance}</dt>
            <dd><Money value={wallet.currentBalance} /></dd>
          </div>
          <div className="flex justify-between gap-4">
            <dt className="text-muted-foreground">{text.difference}</dt>
            <dd aria-live="polite" className="text-right font-medium">
              {difference === null ? "—" : difference === "0.00" ? text.noDifference : <Money value={difference} sign="always" />}
            </dd>
          </div>
        </dl>
        <FormField label={text.note} error={errors.note?.message}>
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
