"use client";

import { useState } from "react";
import { FormAlert } from "@/components/common/form-field";
import { Button } from "@/components/ui/button";
import { Dialog, DialogActions } from "@/components/ui/dialog";
import { ApiError } from "@/lib/api-client";
import { vi } from "@/messages/vi";

type ConfirmDialogProps = {
  title: string;
  description: string;
  onConfirm: () => Promise<unknown>;
  /** Backend từ chối bằng một trong các mã này: nêu lý do và đề xuất việc làm thay, nếu có. */
  blocked?: { codes: readonly string[]; reason: string; alternative?: { hint: string; label: string; onSelect: () => Promise<unknown> } };
  onClose: () => void;
};

/** Hỏi lại trước khi xoá. Bị từ chối thì giải thích ngay trong hộp thoại. */
export function ConfirmDialog({ title, description, onConfirm, blocked, onClose }: ConfirmDialogProps) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<Error | null>(null);
  const refusal = error instanceof ApiError && blocked?.codes.includes(error.code) ? blocked : null;
  const alternative = refusal?.alternative;

  async function run(action: () => Promise<unknown>) {
    setBusy(true);
    try {
      await action();
      onClose();
    } catch (cause) {
      setError(cause instanceof ApiError ? cause : new Error(vi.errors.unexpected));
      setBusy(false);
    }
  }

  return (
    <Dialog role="alertdialog" title={title} description={refusal ? alternative?.hint : description} busy={busy} onClose={onClose}>
      <div className="flex flex-col gap-4">
        <FormAlert>{refusal?.reason ?? error?.message}</FormAlert>
        <DialogActions>
          <Button variant="secondary" disabled={busy} onClick={onClose}>{refusal && !alternative ? vi.common.close : vi.common.cancel}</Button>
          {alternative && <Button loading={busy} onClick={() => run(alternative.onSelect)}>{alternative.label}</Button>}
          {!refusal && <Button variant="destructive" loading={busy} onClick={() => run(onConfirm)}>{vi.common.delete}</Button>}
        </DialogActions>
      </div>
    </Dialog>
  );
}
