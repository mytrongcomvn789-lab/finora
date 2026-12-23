import { z } from "zod";
import { todayInVietnam } from "@/lib/date";
import { amountProblem } from "@/lib/money-validation";
import { vi } from "@/messages/vi";
import { FREQUENCIES, MODES } from "./types";

const text = vi.recurring.validation;
const pick = vi.transactions.validation;

/**
 * Tên trường trùng với API để lỗi từ backend hiện đúng ô.
 *
 * @param originalStart ngày bắt đầu của quy tắc đang sửa: giữ nguyên thì được phép ở quá khứ
 */
export const recurringSchema = (originalStart?: string) =>
  z
    .object({
      name: z.string().trim().min(1, text.nameRequired).max(100, vi.common.tooLong(100)),
      type: z.enum(["EXPENSE", "INCOME", "TRANSFER"]),
      amount: z.string(),
      walletId: z.string().min(1, pick.walletRequired),
      toWalletId: z.string(),
      categoryId: z.string(),
      frequency: z.enum(FREQUENCIES),
      mode: z.enum(MODES),
      startDate: z.string().min(1, pick.dateRequired).refine((date) => date === originalStart || date >= todayInVietnam(), text.startInPast),
      /** Rỗng là không có ngày kết thúc. */
      endDate: z.string(),
      note: z.string().trim().max(1000, vi.common.tooLong(1000)),
    })
    .superRefine((values, context) => {
      const fail = (field: keyof typeof values, message: string) => context.addIssue({ code: "custom", path: [field], message });
      const problem = amountProblem(values.amount);
      if (problem) fail("amount", problem);
      if (values.type !== "TRANSFER") {
        if (!values.categoryId) fail("categoryId", pick.categoryRequired);
      } else if (!values.toWalletId) fail("toWalletId", pick.toWalletRequired);
      else if (values.toWalletId === values.walletId) fail("toWalletId", pick.sameWallet);
      if (values.endDate && values.endDate < values.startDate) fail("endDate", text.endBeforeStart);
    });

export type RecurringValues = z.infer<ReturnType<typeof recurringSchema>>;
