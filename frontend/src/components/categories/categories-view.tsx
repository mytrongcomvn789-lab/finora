"use client";

import { Archive, ArchiveRestore, ArrowLeftRight, Pencil, Plus, Trash2 } from "lucide-react";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { toast } from "sonner";
import { ActionMenu, type MenuAction } from "@/components/common/action-menu";
import { ConfirmDialog } from "@/components/common/confirm-dialog";
import { SegmentedControl } from "@/components/common/segmented-control";
import { ErrorState, SkeletonBlock } from "@/components/common/states";
import { PageHeader } from "@/components/layout/page-header";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { useArchiveCategory, useCategories, useDeleteCategory, useUnarchiveCategory } from "@/features/categories/queries";
import type { Category, CategoryType } from "@/features/categories/types";
import { vi } from "@/messages/vi";
import { CategoryFormDialog, TYPE_OPTIONS } from "./category-form-dialog";
import { CategoryIcon } from "./category-icon";

const text = vi.categories;
type Open = { dialog: "create" } | { dialog: "edit" | "delete"; category: Category } | null;

export function CategoriesView() {
  const router = useRouter();
  const categories = useCategories();
  const [type, setType] = useState<CategoryType>("EXPENSE");
  const [open, setOpen] = useState<Open>(null);
  const close = () => setOpen(null);
  const archive = useArchiveCategory();
  const unarchive = useUnarchiveCategory();
  const remove = useDeleteCategory();

  const showError = (error: Error) => toast.error(error.message);
  const archiveNow = (id: number) => archive.mutateAsync(id).then(() => toast.success(text.archivedDone));

  function actionsOf(category: Category): MenuAction[] {
    const edit: MenuAction = { label: vi.common.edit, icon: Pencil, onSelect: () => setOpen({ dialog: "edit", category }) };
    const view: MenuAction = { label: text.viewTransactions, icon: ArrowLeftRight, onSelect: () => router.push(`/transactions?categoryId=${category.id}`) };
    if (category.isSystem) return [view, edit];
    return [
      view,
      edit,
      category.status === "ACTIVE"
        ? { label: vi.common.archive, icon: Archive, onSelect: () => archiveNow(category.id).catch(showError) }
        : { label: vi.common.unarchive, icon: ArchiveRestore, onSelect: () => unarchive.mutateAsync(category.id).then(() => toast.success(text.unarchivedDone), showError) },
      { label: vi.common.delete, icon: Trash2, danger: true, onSelect: () => setOpen({ dialog: "delete", category }) },
    ];
  }

  const shown = categories.data?.filter((category) => category.type === type) ?? [];
  const archived = shown.filter(({ status }) => status === "ARCHIVED");
  const list = (items: Category[]) => (
    <Grid>{items.map((category) => <CategoryItem key={category.id} category={category} actions={actionsOf(category)} />)}</Grid>
  );

  return (
    <>
      <PageHeader
        title={vi.nav.categories}
        titleInTopbar
        actions={
          <Button onClick={() => setOpen({ dialog: "create" })} className="max-md:h-11">
            <Plus aria-hidden size={20} strokeWidth={1.5} />
            {text.add}
          </Button>
        }
      />
      <div className="flex flex-col gap-6">
        <div><SegmentedControl label={text.type} options={TYPE_OPTIONS} value={type} onChange={setType} /></div>
        {categories.isPending ? (
          <Grid>{Array.from({ length: 9 }, (_, index) => <li key={index}><SkeletonBlock className="h-17" /></li>)}</Grid>
        ) : !categories.data ? (
          <ErrorState message={categories.error?.message ?? vi.errors.unexpected} onRetry={() => categories.refetch()} />
        ) : (
          <>
            {/* Danh mục "Khác" không xoá hay lưu trữ được nên danh sách này không bao giờ trống */}
            {list(shown.filter(({ status }) => status === "ACTIVE"))}
            {archived.length > 0 && (
              <details>
                <summary className="flex h-11 w-fit cursor-pointer items-center text-sm font-medium text-muted-foreground hover:text-foreground">{text.archived(archived.length)}</summary>
                <div className="mt-2">{list(archived)}</div>
              </details>
            )}
          </>
        )}
      </div>

      {(open?.dialog === "create" || open?.dialog === "edit") && (
        <CategoryFormDialog
          category={open.dialog === "edit" ? open.category : undefined}
          defaultType={type}
          onSaved={(saved) => setType(saved.type)}
          onClose={close}
        />
      )}
      {open?.dialog === "delete" && (
        <ConfirmDialog
          title={text.deleteTitle(open.category.name)}
          description={text.deleteHint}
          onConfirm={() => remove.mutateAsync(open.category.id).then(() => toast.success(text.deleted))}
          blocked={{
            reasons: { CATEGORY_HAS_TRANSACTIONS: text.deleteBlocked, CATEGORY_IN_USE: text.deleteBlocked },
            alternative: open.category.status === "ACTIVE"
              ? { hint: text.archiveHint, label: vi.common.archive, onSelect: () => archiveNow(open.category.id) }
              : undefined,
          }}
          onClose={close}
        />
      )}
    </>
  );
}

function CategoryItem({ category, actions }: { category: Category; actions: MenuAction[] }) {
  return (
    <li className="flex items-center gap-3 rounded-2xl border bg-card py-3 pr-2 pl-4 shadow-card">
      <CategoryIcon icon={category.icon} color={category.color} />
      <div className="min-w-0 flex-1">
        <p className="text-sm font-medium wrap-break-word">{category.name}</p>
        {category.description && <p className="truncate text-xs text-muted-foreground">{category.description}</p>}
      </div>
      {category.isSystem ? <Badge>{text.isSystem}</Badge> : category.isDefault && <Badge>{text.isDefault}</Badge>}
      <ActionMenu label={vi.common.actionsFor(category.name)} actions={actions} className="shrink-0" />
    </li>
  );
}

function Grid({ children }: { children: React.ReactNode }) {
  return <ul className="grid grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-3">{children}</ul>;
}
