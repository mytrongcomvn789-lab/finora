"use client";

import { Pause, Pencil, Play, SkipForward, Trash2 } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import type { MenuAction } from "@/components/common/action-menu";
import { ConfirmDialog } from "@/components/common/confirm-dialog";
import { useDeleteRule, usePauseRule, useResumeRule, useSkipNext } from "@/features/recurring/queries";
import type { RecurringRule } from "@/features/recurring/types";
import { useFormats } from "@/features/settings/formats";
import { formatDate } from "@/lib/date";
import { vi } from "@/messages/vi";
import { RecurringFormDialog } from "./recurring-form-dialog";

const text = vi.recurring;

/** Menu của một quy tắc và hộp thoại đang mở, dùng chung cho danh sách và trang chi tiết. */
export function useRuleActions(rule: RecurringRule, onDeleted?: () => void): { actions: MenuAction[]; dialog: React.ReactNode } {
  const [open, setOpen] = useState<"edit" | "delete" | null>(null);
  const { dateFormat } = useFormats();
  const pause = usePauseRule();
  const resume = useResumeRule();
  const skipNext = useSkipNext();
  const remove = useDeleteRule();
  const close = () => setOpen(null);
  const run = (mutation: { mutateAsync: (id: number) => Promise<RecurringRule> }, done: (saved: RecurringRule) => string) => () =>
    void mutation.mutateAsync(rule.id).then((saved) => toast.success(done(saved)), (error: Error) => toast.error(error.message));

  const actions: MenuAction[] = [];
  if (rule.status === "ACTIVE" && rule.nextRunDate) {
    // Bỏ qua thì không lấy lại được, nên nói rõ là kỳ nào
    const next = formatDate(rule.nextRunDate, dateFormat);
    actions.push({ label: text.skipNext(next), icon: SkipForward, onSelect: run(skipNext, () => text.skippedNext(next)) });
    actions.push({ label: text.pause, icon: Pause, onSelect: run(pause, () => text.paused) });
  }
  if (rule.status === "PAUSED") {
    actions.push({ label: text.resume, icon: Play, onSelect: run(resume, ({ status }) => (status === "ENDED" ? text.resumedEnded : text.resumed)) });
  }
  actions.push({ label: vi.common.edit, icon: Pencil, onSelect: () => setOpen("edit") });
  actions.push({ label: vi.common.delete, icon: Trash2, danger: true, onSelect: () => setOpen("delete") });

  const dialog = open === "edit" ? <RecurringFormDialog rule={rule} onClose={close} /> : open === "delete" && (
    <ConfirmDialog
      title={text.deleteTitle(rule.name)}
      description={text.deleteHint}
      onConfirm={async () => {
        await remove.mutateAsync(rule.id);
        toast.success(text.deleted);
        onDeleted?.();
      }}
      onClose={close}
    />
  );
  return { actions, dialog };
}
