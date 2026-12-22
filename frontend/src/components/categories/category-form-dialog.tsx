"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { Controller, useForm } from "react-hook-form";
import { toast } from "sonner";
import { FormAlert, FormField } from "@/components/common/form-field";
import { SegmentedControl } from "@/components/common/segmented-control";
import { Button } from "@/components/ui/button";
import { Dialog, DialogActions } from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { useSaveCategory } from "@/features/categories/queries";
import { categorySchema, type CategoryValues } from "@/features/categories/schemas";
import type { Category, CategoryType } from "@/features/categories/types";
import { showApiError } from "@/lib/form-errors";
import { vi } from "@/messages/vi";
import { CATEGORY_COLORS } from "./icon-options";
import { ColorPicker, IconPicker } from "./pickers";

const text = vi.categories;
export const TYPE_OPTIONS = (["EXPENSE", "INCOME"] as const).map((value) => ({ value, label: text.types[value] }));

type CategoryFormDialogProps = {
  /** Không có là tạo mới. */
  category?: Category;
  /** Loại chọn sẵn khi tạo mới. */
  defaultType: CategoryType;
  onSaved: (category: Category) => void;
  onClose: () => void;
};

export function CategoryFormDialog({ category, defaultType, onSaved, onClose }: CategoryFormDialogProps) {
  const form = useForm<CategoryValues>({
    resolver: zodResolver(categorySchema),
    defaultValues: {
      name: category?.name ?? "",
      type: category?.type ?? defaultType,
      icon: category?.icon ?? "circle-ellipsis",
      color: category?.color ?? CATEGORY_COLORS[0].value,
      description: category?.description ?? "",
    },
  });
  const { errors, isSubmitting } = form.formState;
  const save = useSaveCategory(category?.id);

  const submit = form.handleSubmit(async (values) => {
    try {
      const saved = await save.mutateAsync(values);
      toast.success(category ? text.saved : text.created);
      onSaved(saved);
      onClose();
    } catch (error) {
      showApiError(form, error, { CATEGORY_NAME_DUPLICATE: "name" });
    }
  });

  return (
    <Dialog title={category ? text.editTitle : text.add} busy={isSubmitting} onClose={onClose}>
      <form method="post" noValidate onSubmit={submit} className="flex flex-col gap-4">
        <FormAlert>{errors.root?.message}</FormAlert>
        {!category?.isSystem && (
          <div>
            <Controller
              control={form.control}
              name="type"
              render={({ field }) => <SegmentedControl label={text.type} options={TYPE_OPTIONS} value={field.value} onChange={field.onChange} />}
            />
          </div>
        )}
        <FormField label={text.name} error={errors.name?.message}>
          {(control) => <Input {...control} {...form.register("name")} autoComplete="off" />}
        </FormField>
        <Controller control={form.control} name="icon" render={({ field }) => <IconPicker label={text.icon} value={field.value} onChange={field.onChange} />} />
        <Controller control={form.control} name="color" render={({ field }) => <ColorPicker label={text.color} value={field.value} onChange={field.onChange} />} />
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
