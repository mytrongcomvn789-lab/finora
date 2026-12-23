"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { TriangleAlert } from "lucide-react";
import { useState } from "react";
import { Controller, useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { CategorySelect } from "@/components/common/category-select";
import { DatePicker } from "@/components/common/date-picker";
import { FormAlert, FormField, FormNotice } from "@/components/common/form-field";
import { Money } from "@/components/common/money";
import { MoneyInput } from "@/components/common/money-input";
import { SegmentedControl } from "@/components/common/segmented-control";
import { WalletSelect } from "@/components/common/wallet-select";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import type { Category } from "@/features/categories/types";
import { useGoals } from "@/features/goals/queries";
import { type BalancePreview, previewBalances } from "@/features/transactions/preview";
import { useCreateTransaction, useUpdateTransaction } from "@/features/transactions/queries";
import { transactionSchema, type TransactionValues } from "@/features/transactions/schemas";
import type { Transaction, TransactionType } from "@/features/transactions/types";
import type { Wallet } from "@/features/wallets/types";
import { todayInVietnam } from "@/lib/date";
import { showApiError } from "@/lib/form-errors";
import { parseMoneyInput } from "@/lib/money";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

const text = vi.transactions;
const TYPE_OPTIONS = (["EXPENSE", "INCOME", "TRANSFER"] satisfies TransactionType[]).map((value) => ({ value, label: text.types[value] }));
const idOf = (value: string) => (value ? Number(value) : null);

type TransactionFormProps = {
  /** Không có là tạo mới. */
  transaction?: Transaction;
  wallets: Wallet[];
  categories: Category[];
  defaultWalletId?: number | null;
  /** Sau khi lưu xong hoặc bấm Huỷ. */
  onDone: () => void;
};

export function TransactionForm({ transaction, wallets, categories, defaultWalletId, onDone }: TransactionFormProps) {
  // Bản lúc mở form: tải lại giữa chừng thì backend vẫn phát hiện được thay đổi ở nơi khác
  const [original] = useState(transaction);
  // Một mã cho mỗi lần mở form: gửi lại khi mạng chập chờn thì backend không ghi hai lần
  const [clientRequestId] = useState(() => crypto.randomUUID());
  const form = useForm<TransactionValues>({
    resolver: zodResolver(transactionSchema),
    defaultValues: {
      type: original?.type ?? "EXPENSE",
      amount: original ? parseMoneyInput(original.amount) ?? "" : "",
      walletId: String(original?.wallet.id ?? defaultWalletId ?? ""),
      toWalletId: String(original?.toWallet?.id ?? ""),
      categoryId: String(original?.category?.id ?? ""),
      transactionDate: original?.transactionDate ?? todayInVietnam(),
      title: original?.title ?? "",
      note: original?.note ?? "",
    },
  });
  const { errors, isSubmitting } = form.formState;
  const [type, amount, walletId, toWalletId] = useWatch({ control: form.control, name: ["type", "amount", "walletId", "toWalletId"] });
  const create = useCreateTransaction();
  const update = useUpdateTransaction(original?.id ?? 0);
  const isTransfer = type === "TRANSFER";
  const isAdjustment = type === "ADJUSTMENT";

  const units = parseMoneyInput(amount);
  const source = idOf(walletId);
  const target = isTransfer ? idOf(toWalletId) : null;
  const preview = previewBalances(
    wallets,
    units !== null && units !== "0" && source !== null && source !== target ? { type, amount: units, walletId: source, toWalletId: target } : null,
    original && { type: original.type, amount: original.amount, walletId: original.wallet.id, toWalletId: original.toWallet?.id ?? null },
  );

  function changeType(next: TransactionType) {
    form.setValue("type", next);
    // Danh mục chi không dùng được cho khoản thu và ngược lại
    form.setValue("categoryId", "");
    form.clearErrors();
  }

  const submit = form.handleSubmit(async (values) => {
    const body = {
      type: values.type,
      walletId: Number(values.walletId),
      toWalletId: isTransfer ? Number(values.toWalletId) : null,
      categoryId: isTransfer || isAdjustment ? null : Number(values.categoryId),
      amount: parseMoneyInput(values.amount) ?? "",
      title: values.title,
      note: values.note,
      transactionDate: values.transactionDate,
    };
    try {
      await (original ? update.mutateAsync({ ...body, version: original.version }) : create.mutateAsync({ ...body, clientRequestId }));
      toast.success(original ? text.saved : text.created);
      onDone();
    } catch (error) {
      showApiError(form, error);
    }
  });

  return (
    <form method="post" noValidate onSubmit={submit} className="grid items-start gap-6 lg:grid-cols-[minmax(0,1fr)_20rem]">
      <div className="flex flex-col gap-5 rounded-2xl border bg-card p-5 shadow-card md:p-6">
        <FormAlert>{errors.root?.message ?? errors.type?.message}</FormAlert>
        {isAdjustment
          ? <p className="text-sm text-muted-foreground">{text.adjustmentHint}</p>
          : <div><SegmentedControl label={text.type} options={TYPE_OPTIONS} value={type} onChange={changeType} /></div>}
        <FormField label={text.amount} error={errors.amount?.message}>
          {(control) => (
            <Controller
              control={form.control}
              name="amount"
              render={({ field }) => <MoneyInput {...control} {...field} allowNegative={isAdjustment} className="h-14 text-2xl font-medium max-md:h-14 md:text-2xl" />}
            />
          )}
        </FormField>
        {!isAdjustment && (
          <div className="grid gap-5 sm:grid-cols-2">
            <FormField label={isTransfer ? text.fromWallet : text.wallet} error={errors.walletId?.message}>
              {(control) => <WalletSelect {...control} {...form.register("walletId")} wallets={wallets} keep={original?.wallet.id} className="max-md:h-11" />}
            </FormField>
            {isTransfer && (
              <FormField label={text.toWallet} error={errors.toWalletId?.message}>
                {(control) => <WalletSelect {...control} {...form.register("toWalletId")} wallets={wallets} keep={original?.toWallet?.id} className="max-md:h-11" />}
              </FormField>
            )}
          </div>
        )}
        {isTransfer && <GoalNote wallets={wallets} sourceId={source} targetId={target} />}
        {!isTransfer && !isAdjustment && (
          <Controller
            control={form.control}
            name="categoryId"
            render={({ field }) => (
              <CategorySelect
                ref={field.ref}
                label={text.category}
                categories={categories.filter((category) => category.type === type)}
                value={field.value}
                onChange={field.onChange}
                error={errors.categoryId?.message}
              />
            )}
          />
        )}
        <div className="grid gap-5 sm:grid-cols-2">
          <FormField label={text.date} error={errors.transactionDate?.message}>
            {(control) => (
              <Controller control={form.control} name="transactionDate" render={({ field: { value, onChange, onBlur, ref } }) => (
                <DatePicker {...control} label={text.date} value={value} onChange={onChange} onBlur={onBlur} ref={ref} />
              )} />
            )}
          </FormField>
          <FormField label={text.name} error={errors.title?.message}>
            {(control) => <Input {...control} {...form.register("title")} placeholder={text.namePlaceholder} autoComplete="off" className="max-md:h-11" />}
          </FormField>
        </div>
        <FormField label={text.note} error={errors.note?.message}>
          {(control) => <Textarea {...control} {...form.register("note")} />}
        </FormField>
      </div>
      <PreviewCard items={preview} />
      <div className="flex gap-2 max-sm:*:h-11 max-sm:*:flex-1 sm:justify-end">
        <Button variant="secondary" disabled={isSubmitting} onClick={onDone}>{vi.common.cancel}</Button>
        <Button type="submit" loading={isSubmitting}>{vi.common.save}</Button>
      </div>
    </form>
  );
}

/** Chuyển tiền vào hoặc ra ví của mục tiêu được ghi nhận là góp hoặc rút, nên nói trước cho người dùng biết. */
function GoalNote({ wallets, sourceId, targetId }: { wallets: Wallet[]; sourceId: number | null; targetId: number | null }) {
  const goalOf = (walletId: number | null) => wallets.find(({ id }) => id === walletId)?.linkedGoalId ?? null;
  const links = ([["WITHDRAWAL", goalOf(sourceId)], ["DEPOSIT", goalOf(targetId)]] as const).filter(([, goalId]) => goalId !== null);
  const goals = useGoals({ enabled: links.length > 0 });
  const notes = sourceId === targetId ? [] : links.flatMap(([direction, goalId]) => {
    const goal = goals.data?.find(({ id }) => id === goalId);
    return goal ? [vi.goals.transferNote[direction](goal.name)] : [];
  });
  return notes.length > 0 ? <FormNotice>{notes.join(" ")}</FormNotice> : null;
}

function PreviewCard({ items }: { items: BalancePreview[] }) {
  return (
    <section aria-label={text.balanceAfter} className="rounded-2xl border bg-card p-5 text-sm shadow-card lg:row-span-2">
      <h2 className="font-medium">{text.balanceAfter}</h2>
      {items.length === 0 ? <p className="mt-2 text-muted-foreground">{text.balanceAfterHint}</p> : (
        <ul className="mt-3 flex flex-col gap-3">
          {items.map(({ wallet, after }) => {
            const negative = after.startsWith("-");
            return (
              <li key={wallet.id}>
                <p className="truncate text-muted-foreground">{wallet.name}</p>
                <Money value={after} className={cn("text-lg font-medium", negative && "text-expense")} />
                {negative && (
                  <p className={cn("mt-1 flex items-center gap-1 text-xs", wallet.type === "SAVINGS" ? "text-expense" : "text-warning")}>
                    <TriangleAlert aria-hidden size={12} strokeWidth={1.5} />
                    {wallet.type === "SAVINGS" ? vi.wallets.savingsNegative : text.willBeNegative}
                  </p>
                )}
              </li>
            );
          })}
        </ul>
      )}
    </section>
  );
}
