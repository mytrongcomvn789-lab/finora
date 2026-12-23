import { z } from "zod";
import { todayInVietnam } from "@/lib/date";
import { parseMoneyInput, subtractMoney } from "@/lib/money";
import { vi } from "@/messages/vi";
import type { ContributionDirection, Goal } from "./types";

const text = vi.goals.validation;

/** Lỗi của ô số tiền phải lớn hơn 0, hoặc `null` nếu hợp lệ. */
function amountProblem(amount: string): string | null {
  const units = parseMoneyInput(amount);
  if (units === null) return vi.money.required;
  return units === "0" || units.startsWith("-") ? text.amountPositive : null;
}

/** Tên trường trùng với API để lỗi từ backend hiện đúng ô. */
export const goalSchema = z
  .object({
    name: z.string().trim().min(1, text.nameRequired).max(100, vi.common.tooLong(100)),
    targetAmount: z.string(),
    startDate: z.string().min(1, text.dateRequired),
    targetDate: z.string(),
    /** Rỗng là tạo ví tiết kiệm mới. */
    walletId: z.string(),
    description: z.string().trim().max(500, vi.common.tooLong(500)),
  })
  .superRefine(({ targetAmount, startDate, targetDate }, context) => {
    const problem = amountProblem(targetAmount);
    if (problem) context.addIssue({ code: "custom", path: ["targetAmount"], message: problem });
    if (targetDate && targetDate < startDate) context.addIssue({ code: "custom", path: ["targetDate"], message: text.targetBeforeStart });
  });

export type GoalValues = z.infer<typeof goalSchema>;

/** Báo sớm khi rút quá số đang có; backend vẫn kiểm tra lại theo số dư mới nhất. */
export const contributionSchema = (direction: ContributionDirection, { currentAmount }: Pick<Goal, "currentAmount">) =>
  z
    .object({
      walletId: z.string().min(1, text.walletRequired),
      amount: z.string(),
      contributionDate: z.string().min(1, text.dateRequired).refine((date) => date <= todayInVietnam(), text.dateInFuture),
      note: z.string().trim().max(1000, vi.common.tooLong(1000)),
    })
    .superRefine(({ amount }, context) => {
      const tooMuch = () => direction === "WITHDRAWAL" && subtractMoney(currentAmount, parseMoneyInput(amount) ?? "0").startsWith("-");
      const problem = amountProblem(amount) ?? (tooMuch() ? text.withdrawTooMuch : null);
      if (problem) context.addIssue({ code: "custom", path: ["amount"], message: problem });
    });

export type ContributionValues = z.infer<ReturnType<typeof contributionSchema>>;
