"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { Controller, useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { DatePicker } from "@/components/common/date-picker";
import { FormAlert, FormField } from "@/components/common/form-field";
import { MoneyInput } from "@/components/common/money-input";
import { Button } from "@/components/ui/button";
import { Dialog, DialogActions } from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import { suggestedStart } from "@/features/budgets/period";
import { useCreateBudget, useUpdateBudget } from "@/features/budgets/queries";
import { ALL_EXPENSES, budgetSchema, type BudgetValues } from "@/features/budgets/schemas";
import { BUDGET_PERIODS, type Budget, type BudgetPeriod } from "@/features/budgets/types";
import { useCategories } from "@/features/categories/queries";
import { addMonths, todayInVietnam } from "@/lib/date";
import { showApiError } from "@/lib/form-errors";
import { parseMoneyInput } from "@/lib/money";
import { vi } from "@/messages/vi";

const text = vi.budgets;
const MAX_YEARS_AHEAD = 10;

/** Không có `budget` là tạo mới. */
export function BudgetFormDialog({ budget, onClose }: { budget?: Budget; onClose: () => void }) {
  // Bản lúc mở form: tải lại giữa chừng thì backend vẫn phát hiện được thay đổi ở nơi khác
  const [original] = useState(budget);
  const categories = useCategories();
  const form = useForm<BudgetValues>({
    resolver: zodResolver(budgetSchema),
    defaultValues: {
      name: original?.name ?? "",
      categoryId: original ? String(original.category?.id ?? ALL_EXPENSES) : "",
      amount: original ? parseMoneyInput(original.amount) ?? "" : "",
      period: original?.period ?? "MONTHLY",
      startDate: original?.startDate ?? suggestedStart("MONTHLY"),
      endDate: original?.endDate ?? "",
    },
  });
  const { errors, isSubmitting, dirtyFields } = form.formState;
  const [period, startDate, endDate] = useWatch({ control: form.control, name: ["period", "startDate", "endDate"] });
  const create = useCreateBudget();
  const update = useUpdateBudget(original?.id ?? 0);
  const lastDate = addMonths(todayInVietnam(), MAX_YEARS_AHEAD * 12);

  // Danh mục đang dùng luôn có trong danh sách, kể cả khi đã lưu trữ hoặc danh sách chưa tải xong
  const kept = original?.category;
  const active = categories.data?.filter(({ type, status }) => type === "EXPENSE" && status === "ACTIVE") ?? [];
  const options = kept && !active.some(({ id }) => id === kept.id) ? [kept, ...active] : active;

  /** Tạo mới: điền sẵn tên và ngày bắt đầu chừng nào người dùng chưa tự sửa. */
  function suggestName(categoryId: string) {
    if (original || dirtyFields.name) return;
    const name = categoryId === ALL_EXPENSES ? text.allExpenses : active.find(({ id }) => String(id) === categoryId)?.name;
    form.setValue("name", name ?? "", { shouldValidate: form.formState.isSubmitted });
  }
  function suggestStart(next: BudgetPeriod) {
    if (!original && !dirtyFields.startDate) form.setValue("startDate", suggestedStart(next));
  }

  const submit = form.handleSubmit(async (values) => {
    const body = {
      ...values,
      categoryId: values.categoryId === ALL_EXPENSES ? null : Number(values.categoryId),
      amount: parseMoneyInput(values.amount) ?? "",
      endDate: values.endDate || null,
    };
    try {
      await (original ? update.mutateAsync({ ...body, version: original.version }) : create.mutateAsync(body));
      toast.success(original ? text.saved : text.created);
      onClose();
    } catch (error) {
      showApiError(form, error, { BUDGET_DUPLICATE: "categoryId", CATEGORY_ARCHIVED: "categoryId", CATEGORY_TYPE_MISMATCH: "categoryId" });
    }
  });

  return (
    <Dialog title={original ? text.editTitle : text.add} busy={isSubmitting} onClose={onClose}>
      <form method="post" noValidate onSubmit={submit} className="flex flex-col gap-4">
        <FormAlert>{errors.root?.message}</FormAlert>
        <FormField label={text.scope} error={errors.categoryId?.message}>
          {(control) => (
            <Select {...control} {...form.register("categoryId", { onChange: (event) => suggestName(event.target.value) })} className="max-md:h-11">
              <option value="">{text.chooseScope}</option>
              <option value={ALL_EXPENSES}>{text.allExpensesOption}</option>
              {options.map(({ id, name, status }) => (
                <option key={id} value={id}>{status === "ACTIVE" ? name : vi.transactions.archivedOption(name)}</option>
              ))}
            </Select>
          )}
        </FormField>
        <FormField label={text.name} error={errors.name?.message}>
          {(control) => <Input {...control} {...form.register("name")} autoComplete="off" className="max-md:h-11" />}
        </FormField>
        <FormField label={text.amount} hint={original && text.amountEditHint} error={errors.amount?.message}>
          {(control) => <Controller control={form.control} name="amount" render={({ field }) => <MoneyInput {...control} {...field} />} />}
        </FormField>
        <FormField label={text.period} hint={period === "CUSTOM" ? text.customHint : text.repeatHint} error={errors.period?.message}>
          {(control) => (
            <Select {...control} {...form.register("period", { onChange: (event) => suggestStart(event.target.value) })} className="max-md:h-11">
              {BUDGET_PERIODS.map((value) => <option key={value} value={value}>{text.periods[value]}</option>)}
            </Select>
          )}
        </FormField>
        <div className="grid items-start gap-4 sm:grid-cols-2">
          <FormField label={text.startDate} hint={text.startHint} error={errors.startDate?.message}>
            {(control) => (
              <Controller control={form.control} name="startDate" render={({ field }) => (
                <DatePicker {...control} {...field} label={text.startDate} max={lastDate} />
              )} />
            )}
          </FormField>
          <div>
            <FormField label={period === "CUSTOM" ? text.endDate : text.endDateOptional} error={errors.endDate?.message}>
              {(control) => (
                <Controller control={form.control} name="endDate" render={({ field }) => (
                  <DatePicker {...control} {...field} label={text.endDate} min={startDate} max={lastDate} />
                )} />
              )}
            </FormField>
            {endDate && period !== "CUSTOM" && (
              <Button variant="link" onClick={() => form.setValue("endDate", "", { shouldDirty: true, shouldValidate: true })} className="h-11 px-0">{text.clearEndDate}</Button>
            )}
          </div>
        </div>
        <DialogActions>
          <Button variant="secondary" disabled={isSubmitting} onClick={onClose}>{vi.common.cancel}</Button>
          <Button type="submit" loading={isSubmitting}>{vi.common.save}</Button>
        </DialogActions>
      </form>
    </Dialog>
  );
}
