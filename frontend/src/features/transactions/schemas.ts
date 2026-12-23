import { z } from "zod";
import { todayInVietnam } from "@/lib/date";
import { parseMoneyInput } from "@/lib/money";
import { vi } from "@/messages/vi";
import { TRANSACTION_TYPES } from "./filters";

const text = vi.transactions.validation;

/** Ô chọn của trình duyệt trả chuỗi; rỗng nghĩa là chưa chọn. Tên trường trùng với API để lỗi từ backend hiện đúng ô. */
export const transactionSchema = z
  .object({
    type: z.enum(TRANSACTION_TYPES),
    amount: z.string(),
    walletId: z.string().min(1, text.walletRequired),
    toWalletId: z.string(),
    categoryId: z.string(),
    transactionDate: z.string().min(1, text.dateRequired).refine((date) => date <= todayInVietnam(), text.dateInFuture),
    title: z.string().trim().max(100, vi.common.tooLong(100)),
    note: z.string().trim().max(1000, vi.common.tooLong(1000)),
  })
  .superRefine((values, context) => {
    const fail = (field: keyof typeof values, message: string) => context.addIssue({ code: "custom", path: [field], message });
    const amount = parseMoneyInput(values.amount);
    if (amount === null) fail("amount", vi.money.required);
    else if (amount === "0") fail("amount", text.amountZero);
    else if (values.type !== "ADJUSTMENT" && amount.startsWith("-")) fail("amount", text.amountNegative);
    if (values.type === "TRANSFER") {
      if (!values.toWalletId) fail("toWalletId", text.toWalletRequired);
      else if (values.toWalletId === values.walletId) fail("toWalletId", text.sameWallet);
    }
    if ((values.type === "INCOME" || values.type === "EXPENSE") && !values.categoryId) fail("categoryId", text.categoryRequired);
  });

export type TransactionValues = z.infer<typeof transactionSchema>;
