import { vi } from "@/messages/vi";
import { parseMoneyInput } from "./money";

/** Lỗi của ô số tiền phải lớn hơn 0, hoặc `null` nếu hợp lệ. */
export function amountProblem(amount: string): string | null {
  const units = parseMoneyInput(amount);
  if (units === null) return vi.money.required;
  return units === "0" || units.startsWith("-") ? vi.money.positive : null;
}
