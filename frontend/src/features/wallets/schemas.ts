import { z } from "zod";
import { parseMoneyInput } from "@/lib/money";
import { vi } from "@/messages/vi";
import { WALLET_TYPES, type WalletType } from "./types";

const money = z.string().refine((value) => parseMoneyInput(value) !== null, vi.money.required);
const isNegative = (value: string) => parseMoneyInput(value)?.startsWith("-") ?? false;
const savingsNegative = (path: string) => ({ path: [path], message: vi.wallets.savingsNegative });

export const walletSchema = z
  .object({
    name: z.string().trim().min(1, vi.wallets.nameRequired).max(100, vi.common.tooLong(100)),
    type: z.enum(WALLET_TYPES),
    description: z.string().trim().max(500, vi.common.tooLong(500)),
    /** Bỏ trống nghĩa là 0. */
    initialBalance: z.literal("").or(money),
  })
  .refine(({ type, initialBalance }) => type !== "SAVINGS" || !isNegative(initialBalance), savingsNegative("initialBalance"));

export const adjustmentSchema = (type: WalletType) =>
  z
    .object({ actualBalance: money, note: z.string().trim().max(1000, vi.common.tooLong(1000)) })
    .refine(({ actualBalance }) => type !== "SAVINGS" || !isNegative(actualBalance), savingsNegative("actualBalance"));

export type WalletValues = z.infer<typeof walletSchema>;
export type AdjustmentValues = z.infer<ReturnType<typeof adjustmentSchema>>;
