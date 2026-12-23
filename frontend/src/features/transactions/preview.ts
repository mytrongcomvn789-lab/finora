import type { Wallet } from "@/features/wallets/types";
import { addMoney, subtractMoney } from "@/lib/money";
import type { TransactionType } from "./types";

export type Movement = { type: TransactionType; amount: string; walletId: number; toWalletId: number | null };
export type BalancePreview = { wallet: Wallet; after: string };

/** Tác động của giao dịch lên từng ví, giống cách backend sinh bút toán. */
function effects({ type, amount, walletId, toWalletId }: Movement): [walletId: number, change: string][] {
  const out = subtractMoney("0", amount);
  if (type === "EXPENSE") return [[walletId, out]];
  if (type === "TRANSFER") return toWalletId === null ? [[walletId, out]] : [[walletId, out], [toWalletId, amount]];
  return [[walletId, amount]];
}

/**
 * Số dư các ví liên quan sau khi lưu. Khi sửa, `before` là giao dịch cũ: tác động cũ được trả lại trước.
 * Chỉ để xem trước, số chính thức do backend tính.
 */
export function previewBalances(wallets: Wallet[], after: Movement | null, before: Movement | null = null): BalancePreview[] {
  if (!after) return [];
  const changes = new Map<number, string>();
  const add = (id: number, change: string) => changes.set(id, addMoney(changes.get(id) ?? "0", change));
  for (const [id, change] of effects(after)) add(id, change);
  for (const [id, change] of before ? effects(before) : []) add(id, subtractMoney("0", change));
  return [...changes].flatMap(([id, change]) => {
    const wallet = wallets.find((item) => item.id === id);
    return wallet ? [{ wallet, after: addMoney(wallet.currentBalance, change) }] : [];
  });
}
