"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { Wallet as WalletIcon } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { Controller, useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { CategorySelect } from "@/components/common/category-select";
import { DatePicker } from "@/components/common/date-picker";
import { FormAlert, FormField } from "@/components/common/form-field";
import { MoneyInput } from "@/components/common/money-input";
import { SegmentedControl } from "@/components/common/segmented-control";
import { EmptyState, ErrorState, SkeletonBlock } from "@/components/common/states";
import { WalletSelect } from "@/components/common/wallet-select";
import { GoalNote } from "@/components/transactions/goal-note";
import { Button, buttonVariants } from "@/components/ui/button";
import { Dialog, DialogActions } from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import { Textarea } from "@/components/ui/textarea";
import { useCategories } from "@/features/categories/queries";
import type { Category } from "@/features/categories/types";
import { useSaveRule } from "@/features/recurring/queries";
import { describeSchedule, mayFallOnMonthEnd } from "@/features/recurring/schedule";
import { recurringSchema, type RecurringValues } from "@/features/recurring/schemas";
import { FREQUENCIES, MODES, type RecurringRule, type RecurringType } from "@/features/recurring/types";
import { useSettings } from "@/features/settings/queries";
import { useWallets } from "@/features/wallets/queries";
import type { Wallet } from "@/features/wallets/types";
import { addMonths, todayInVietnam } from "@/lib/date";
import { showApiError } from "@/lib/form-errors";
import { parseMoneyInput } from "@/lib/money";
import { vi } from "@/messages/vi";

const text = vi.recurring;
const fields = vi.transactions;
const TYPE_OPTIONS = (["EXPENSE", "INCOME", "TRANSFER"] satisfies RecurringType[]).map((value) => ({ value, label: fields.types[value] }));
const MODE_OPTIONS = MODES.map((value) => ({ value, label: text.modes[value] }));
const MAX_YEARS_AHEAD = 50;
const WIDE = "sm:max-w-2xl";
const idOf = (value: string) => (value ? Number(value) : null);

/** Không có `rule` là tạo mới. Chờ có đủ ví và danh mục rồi mới vẽ form, để ô chọn hiện đúng giá trị ngay từ đầu. */
export function RecurringFormDialog({ rule, onClose }: { rule?: RecurringRule; onClose: () => void }) {
  const wallets = useWallets();
  const categories = useCategories();
  const settings = useSettings();
  const failed = [wallets, categories].find(({ isError, data }) => isError && !data);
  if (wallets.data?.items.some(({ status }) => status === "ACTIVE") && categories.data && !settings.isPending) {
    return (
      <RecurringForm rule={rule} wallets={wallets.data.items} categories={categories.data} defaultWalletId={settings.data?.defaultWalletId} onClose={onClose} />
    );
  }
  return (
    <Dialog title={rule ? text.editTitle : text.add} onClose={onClose} className={WIDE}>
      <div className="pb-6">
        {failed ? <ErrorState message={failed.error?.message ?? vi.errors.unexpected} onRetry={() => failed.refetch()} />
          : wallets.data && categories.data && !settings.isPending ? (
            <EmptyState
              bare
              icon={WalletIcon}
              title={fields.noWallets}
              description={text.noWalletsHint}
              action={<Link href="/wallets" className={buttonVariants()}>{fields.goToWallets}</Link>}
            />
          ) : <SkeletonBlock className="h-96" />}
      </div>
    </Dialog>
  );
}

type RecurringFormProps = {
  rule?: RecurringRule;
  wallets: Wallet[];
  categories: Category[];
  defaultWalletId?: number | null;
  onClose: () => void;
};

function RecurringForm({ rule, wallets, categories, defaultWalletId, onClose }: RecurringFormProps) {
  // Bản lúc mở form: tải lại giữa chừng thì backend vẫn phát hiện được thay đổi ở nơi khác
  const [original] = useState(rule);
  const today = todayInVietnam();
  const form = useForm<RecurringValues>({
    resolver: zodResolver(recurringSchema(original?.startDate)),
    defaultValues: {
      name: original?.name ?? "",
      type: original?.type ?? "EXPENSE",
      amount: original ? parseMoneyInput(original.amount) ?? "" : "",
      walletId: String(original?.wallet.id ?? defaultWalletId ?? ""),
      toWalletId: String(original?.toWallet?.id ?? ""),
      categoryId: String(original?.category?.id ?? ""),
      frequency: original?.frequency ?? "MONTHLY",
      mode: original?.mode ?? "AUTO",
      startDate: original?.startDate ?? today,
      endDate: original?.endDate ?? "",
      note: original?.note ?? "",
    },
  });
  const { errors, isSubmitting } = form.formState;
  const [type, walletId, toWalletId, frequency, mode, startDate, endDate] = useWatch({
    control: form.control,
    name: ["type", "walletId", "toWalletId", "frequency", "mode", "startDate", "endDate"],
  });
  const save = useSaveRule(original);
  const isTransfer = type === "TRANSFER";
  const lastDate = addMonths(today, MAX_YEARS_AHEAD * 12);

  function changeType(next: RecurringType) {
    form.setValue("type", next);
    // Danh mục chi không dùng được cho khoản thu và ngược lại
    form.setValue("categoryId", "");
    form.clearErrors();
  }

  const submit = form.handleSubmit(async (values) => {
    try {
      await save.mutateAsync({
        ...values,
        amount: parseMoneyInput(values.amount) ?? "",
        walletId: Number(values.walletId),
        toWalletId: isTransfer ? Number(values.toWalletId) : null,
        categoryId: isTransfer ? null : Number(values.categoryId),
        endDate: values.endDate || null,
      });
      toast.success(original ? text.saved : text.created);
      onClose();
    } catch (error) {
      showApiError(form, error);
    }
  });

  return (
    <Dialog title={original ? text.editTitle : text.add} description={original && text.editHint} busy={isSubmitting} onClose={onClose} className={WIDE}>
      <form method="post" noValidate onSubmit={submit} className="flex flex-col gap-5">
        <FormAlert>{errors.root?.message}</FormAlert>
        <div><SegmentedControl label={fields.type} options={TYPE_OPTIONS} value={type} onChange={changeType} /></div>
        <div className="grid items-start gap-5 sm:grid-cols-2">
          <FormField label={text.name} error={errors.name?.message}>
            {(control) => <Input {...control} {...form.register("name")} placeholder={text.namePlaceholder} autoComplete="off" className="max-md:h-11" />}
          </FormField>
          <FormField label={fields.amount} error={errors.amount?.message}>
            {(control) => <Controller control={form.control} name="amount" render={({ field }) => <MoneyInput {...control} {...field} />} />}
          </FormField>
          <FormField label={isTransfer ? fields.fromWallet : fields.wallet} error={errors.walletId?.message}>
            {(control) => <WalletSelect {...control} {...form.register("walletId")} wallets={wallets} keep={original?.wallet.id} className="max-md:h-11" />}
          </FormField>
          {isTransfer && (
            <FormField label={fields.toWallet} error={errors.toWalletId?.message}>
              {(control) => <WalletSelect {...control} {...form.register("toWalletId")} wallets={wallets} keep={original?.toWallet?.id} className="max-md:h-11" />}
            </FormField>
          )}
        </div>
        {isTransfer ? <GoalNote wallets={wallets} sourceId={idOf(walletId)} targetId={idOf(toWalletId)} /> : (
          <Controller
            control={form.control}
            name="categoryId"
            render={({ field }) => (
              <CategorySelect
                ref={field.ref}
                label={fields.category}
                categories={categories.filter((category) => category.type === type)}
                value={field.value}
                onChange={field.onChange}
                error={errors.categoryId?.message}
              />
            )}
          />
        )}
        <FormField
          label={text.frequency}
          hint={startDate ? describeSchedule(frequency, startDate) + (mayFallOnMonthEnd(frequency, startDate) ? `. ${text.monthEndHint}` : "") : undefined}
          error={errors.frequency?.message}
        >
          {(control) => (
            <Select {...control} {...form.register("frequency")} className="max-md:h-11">
              {FREQUENCIES.map((value) => <option key={value} value={value}>{text.frequencies[value]}</option>)}
            </Select>
          )}
        </FormField>
        <div className="grid items-start gap-5 sm:grid-cols-2">
          <FormField label={text.startDate} hint={!original && startDate === today ? text.startTodayHint : undefined} error={errors.startDate?.message}>
            {(control) => (
              <Controller control={form.control} name="startDate" render={({ field }) => (
                <DatePicker {...control} {...field} label={text.startDate} min={today} max={lastDate} />
              )} />
            )}
          </FormField>
          <div>
            <FormField label={text.endDateOptional} error={errors.endDate?.message}>
              {(control) => (
                <Controller control={form.control} name="endDate" render={({ field }) => (
                  <DatePicker {...control} {...field} label={text.endDate} min={startDate} max={lastDate} />
                )} />
              )}
            </FormField>
            {endDate && (
              <Button variant="link" onClick={() => form.setValue("endDate", "", { shouldDirty: true, shouldValidate: true })} className="h-11 px-0">{text.clearEndDate}</Button>
            )}
          </div>
        </div>
        <div className="flex flex-col items-start gap-1.5">
          <p aria-hidden className="text-sm font-medium">{text.mode}</p>
          <SegmentedControl label={text.mode} options={MODE_OPTIONS} value={mode} onChange={(next) => form.setValue("mode", next, { shouldDirty: true })} />
          <p aria-live="polite" className="text-sm text-muted-foreground">{text.modeHints[mode]}</p>
        </div>
        <FormField label={fields.note} error={errors.note?.message}>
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
