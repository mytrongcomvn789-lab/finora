"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { Controller, useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { DatePicker } from "@/components/common/date-picker";
import { FormAlert, FormField } from "@/components/common/form-field";
import { MoneyInput } from "@/components/common/money-input";
import { WalletSelect } from "@/components/common/wallet-select";
import { Button } from "@/components/ui/button";
import { Dialog, DialogActions } from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { useCreateGoal, useUpdateGoal } from "@/features/goals/queries";
import { goalSchema, type GoalValues } from "@/features/goals/schemas";
import type { Goal } from "@/features/goals/types";
import { useWallets } from "@/features/wallets/queries";
import { addMonths, todayInVietnam } from "@/lib/date";
import { showApiError } from "@/lib/form-errors";
import { parseMoneyInput } from "@/lib/money";
import { vi } from "@/messages/vi";

const text = vi.goals;
const MAX_YEARS_AHEAD = 50;

/** Không có `goal` là tạo mới. */
export function GoalFormDialog({ goal, onClose }: { goal?: Goal; onClose: () => void }) {
  // Bản lúc mở form: tải lại giữa chừng thì backend vẫn phát hiện được thay đổi ở nơi khác
  const [original] = useState(goal);
  const form = useForm<GoalValues>({
    resolver: zodResolver(goalSchema),
    defaultValues: {
      name: original?.name ?? "",
      targetAmount: original ? parseMoneyInput(original.targetAmount) ?? "" : "",
      startDate: original?.startDate ?? todayInVietnam(),
      targetDate: original?.targetDate ?? "",
      walletId: "",
      description: original?.description ?? "",
    },
  });
  const { errors, isSubmitting } = form.formState;
  const [startDate, targetDate] = useWatch({ control: form.control, name: ["startDate", "targetDate"] });
  const create = useCreateGoal();
  const update = useUpdateGoal(original?.id ?? 0);
  const lastDate = addMonths(todayInVietnam(), MAX_YEARS_AHEAD * 12);
  const wallets = useWallets();
  const freeSavings = wallets.data?.items.filter(({ type, status, linkedGoalId }) => type === "SAVINGS" && status === "ACTIVE" && linkedGoalId === null) ?? [];

  const submit = form.handleSubmit(async ({ walletId, ...values }) => {
    const body = { ...values, targetAmount: parseMoneyInput(values.targetAmount) ?? "", targetDate: values.targetDate || null };
    try {
      await (original
        ? update.mutateAsync({ ...body, version: original.version })
        : create.mutateAsync({ ...body, walletId: walletId ? Number(walletId) : null }));
      toast.success(original ? text.saved : text.created);
      onClose();
    } catch (error) {
      showApiError(form, error);
    }
  });

  return (
    <Dialog title={original ? text.editTitle : text.add} busy={isSubmitting} onClose={onClose}>
      <form method="post" noValidate onSubmit={submit} className="flex flex-col gap-4">
        <FormAlert>{errors.root?.message}</FormAlert>
        <FormField label={text.name} error={errors.name?.message}>
          {(control) => <Input {...control} {...form.register("name")} placeholder={text.namePlaceholder} autoComplete="off" className="max-md:h-11" />}
        </FormField>
        <FormField label={text.target} hint={original && text.targetEditHint} error={errors.targetAmount?.message}>
          {(control) => <Controller control={form.control} name="targetAmount" render={({ field }) => <MoneyInput {...control} {...field} />} />}
        </FormField>
        {!original && (
          <FormField label={text.wallet} hint={text.walletHint} error={errors.walletId?.message}>
            {(control) => <WalletSelect {...control} {...form.register("walletId")} wallets={freeSavings} placeholder={text.newWallet} className="max-md:h-11" />}
          </FormField>
        )}
        <div className="grid items-start gap-4 sm:grid-cols-2">
          <FormField label={text.startDate} error={errors.startDate?.message}>
            {(control) => (
              <Controller control={form.control} name="startDate" render={({ field }) => (
                <DatePicker {...control} {...field} label={text.startDate} max={lastDate} />
              )} />
            )}
          </FormField>
          <div>
            <FormField label={text.targetDateOptional} error={errors.targetDate?.message}>
              {(control) => (
                <Controller control={form.control} name="targetDate" render={({ field }) => (
                  <DatePicker {...control} {...field} label={text.targetDate} min={startDate} max={lastDate} />
                )} />
              )}
            </FormField>
            {targetDate && (
              <Button variant="link" onClick={() => form.setValue("targetDate", "", { shouldDirty: true, shouldValidate: true })} className="h-11 px-0">{text.clearTargetDate}</Button>
            )}
          </div>
        </div>
        <FormField label={vi.common.description} error={errors.description?.message}>
          {(control) => <Textarea {...control} {...form.register("description")} />}
        </FormField>
        <DialogActions>
          <Button variant="secondary" disabled={isSubmitting} onClick={onClose}>{vi.common.cancel}</Button>
          <Button type="submit" loading={isSubmitting}>{vi.common.save}</Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
