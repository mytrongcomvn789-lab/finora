import { toast } from "sonner";
import { useDeleteTransaction, useRestoreTransaction } from "@/features/transactions/queries";
import { vi } from "@/messages/vi";

const UNDO_MS = 10_000;

/** Xoá ngay, không hỏi lại, vì hoàn tác được trong 10 giây (A7). */
export function useDeleteWithUndo() {
  const remove = useDeleteTransaction();
  const restore = useRestoreTransaction();
  const showError = (error: Error) => toast.error(error.message);
  return (id: number) =>
    remove.mutateAsync(id).then(
      () =>
        toast.success(vi.transactions.deleted, {
          duration: UNDO_MS,
          action: {
            label: vi.transactions.undo,
            onClick: () => void restore.mutateAsync(id).then(() => toast.success(vi.transactions.restored), showError),
          },
        }),
      showError,
    );
}
