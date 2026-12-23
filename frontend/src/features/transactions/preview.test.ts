import { expect, it } from "vitest";
import type { Wallet } from "@/features/wallets/types";
import { type Movement, previewBalances } from "./preview";

const wallet = (id: number, currentBalance: string) => ({ id, currentBalance }) as Wallet;
const WALLETS = [wallet(1, "1000000.00"), wallet(2, "50000.00")];
const move = (type: Movement["type"], amount: string, walletId = 1, toWalletId: number | null = null): Movement => ({ type, amount, walletId, toWalletId });
const show = (...args: Parameters<typeof previewBalances>) => previewBalances(...args).map((item) => [item.wallet.id, item.after]);

it("tạo mới: thu cộng, chi trừ, chuyển tiền giữ nguyên tổng", () => {
  expect(show(WALLETS, move("INCOME", "200000"))).toEqual([[1, "1200000.00"]]);
  expect(show(WALLETS, move("EXPENSE", "1200000"))).toEqual([[1, "-200000.00"]]);
  expect(show(WALLETS, move("TRANSFER", "300000", 1, 2))).toEqual([[1, "700000.00"], [2, "350000.00"]]);
  expect(show(WALLETS, move("TRANSFER", "300000"))).toEqual([[1, "700000.00"]]);
  expect(show(WALLETS, null)).toEqual([]);
});

it("sửa: trả lại tác động cũ trước, kể cả khi đổi ví hoặc đổi loại", () => {
  expect(show(WALLETS, move("EXPENSE", "80000"), move("EXPENSE", "100000.00"))).toEqual([[1, "1020000.00"]]);
  expect(show(WALLETS, move("EXPENSE", "100000", 2), move("EXPENSE", "100000.00", 1))).toEqual([[2, "-50000.00"], [1, "1100000.00"]]);
  expect(show(WALLETS, move("INCOME", "100000"), move("TRANSFER", "50000.00", 1, 2))).toEqual([[1, "1150000.00"], [2, "0.00"]]);
  expect(show(WALLETS, move("ADJUSTMENT", "-20000"), move("ADJUSTMENT", "-50000.00"))).toEqual([[1, "1030000.00"]]);
});
