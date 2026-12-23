import { z } from "zod";
import { parseMoneyInput } from "@/lib/money";
import { vi } from "@/messages/vi";
import { BUDGET_PERIODS } from "./types";

const text = vi.budgets.validation;

/** Giá trị của ô danh mục khi ngân sách tính trên tổng chi tiêu; rỗng nghĩa là chưa chọn. */
export const ALL_EXPENSES = "ALL";

/** Tên trường trùng với API để lỗi từ backend hiện đúng ô. */
export const budgetSchema = z
  .object({
    name: z.string().trim().min(1, text.nameRequired).max(100, vi.common.tooLong(100)),
    categoryId: z.string().min(1, text.categoryRequired),
    amount: z.string(),
    period: z.enum(BUDGET_PERIODS),
    startDate: z.string().min(1, text.startRequired),
    endDate: z.string(),
  })
  .superRefine(({ amount, period, startDate, endDate }, context) => {
    const fail = (field: "amount" | "endDate", message: string) => context.addIssue({ code: "custom", path: [field], message });
    const units = parseMoneyInput(amount);
    if (units === null) fail("amount", vi.money.required);
    else if (units === "0" || units.startsWith("-")) fail("amount", text.amountPositive);
    if (endDate && endDate < startDate) fail("endDate", text.endBeforeStart);
    else if (!endDate && period === "CUSTOM") fail("endDate", text.endRequired);
  });

export type BudgetValues = z.infer<typeof budgetSchema>;
