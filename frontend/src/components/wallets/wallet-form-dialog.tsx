"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { toast } from "sonner";
import { FormAlert, FormField } from "@/components/common/form-field";
import { MoneyInput } from "@/components/common/money-input";
import { Button } from "@/components/ui/button";
import { Dialog, DialogActions } from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import { Textarea } from "@/components/ui/textarea";
import { useCreateWallet, useUpdateWallet } from "@/features/wallets/queries";
import { walletSchema, type WalletValues } from "@/features/wallets/schemas";
import { WALLET_TYPES, type Wallet } from "@/features/wallets/types";
import { showApiError } from "@/lib/form-errors";
import { parseMoneyInput } from "@/lib/money";
import { vi } from "@/messages/vi";

const text = vi.wallets;

/** Không có `wallet` là tạo mới. */
export function WalletFormDialog({ wallet, onClose }: { wallet?: Wallet; onClose: () => void }) {
  // Giữ phiên bản lúc mở form: ví tải lại giữa chừng thì backend vẫn phát hiện được thay đổi ở nơi khác
  const [original] = useState(wallet);
  const initialBalance = original ? parseMoneyInput(original.initialBalance) : null;
  const form = useForm<WalletValues>({
    resolver: zodResolver(walletSchema),
    defaultValues: {
      name: original?.name ?? "",
      type: original?.type ?? "CASH",
      description: original?.description ?? "",
      initialBalance: initialBalance === null || initialBalance === "0" ? "" : initialBalance,
    },
  });
  const { errors, isSubmitting } = form.formState;
  const create = useCreateWallet();
  const update = useUpdateWallet(original?.id ?? 0);

  const submit = form.handleSubmit(async (values) => {
    const body = { ...values, initialBalance: parseMoneyInput(values.initialBalance) ?? "0" };
    try {
      await (original ? update.mutateAsync({ ...body, version: original.version }) : create.mutateAsync(body));
      toast.success(original ? text.saved : text.created);
      onClose();
    } catch (error) {
      showApiError(form, error, { SAVINGS_BALANCE_NEGATIVE: "initialBalance", WALLET_TYPE_CHANGE_NOT_ALLOWED: "type" });
    }
  });

  return (
    <Dialog title={original ? text.editTitle : text.add} busy={isSubmitting} onClose={onClose}>
      <form method="post" noValidate onSubmit={submit} className="flex flex-col gap-4">
        <FormAlert>{errors.root?.message}</FormAlert>
        <FormField label={text.name} error={errors.name?.message}>
          {(control) => <Input {...control} {...form.register("name")} placeholder={text.namePlaceholder} autoComplete="off" />}
        </FormField>
        <FormField label={text.type} error={errors.type?.message}>
          {(control) => (
            <Select {...control} {...form.register("type")}>
              {WALLET_TYPES.map((type) => <option key={type} value={type}>{text.types[type]}</option>)}
            </Select>
          )}
        </FormField>
        <FormField label={text.openingBalance} hint={text.openingBalanceHint} error={errors.initialBalance?.message}>
          {(control) => <Controller control={form.control} name="initialBalance" render={({ field }) => <MoneyInput {...control} {...field} allowNegative />} />}
        </FormField>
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
