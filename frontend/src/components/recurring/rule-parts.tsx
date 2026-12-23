import { ArrowLeftRight } from "lucide-react";
import { CategoryIcon } from "@/components/categories/category-icon";
import { Money } from "@/components/common/money";
import { Badge } from "@/components/ui/badge";
import type { RecurringRule, RecurringStatus } from "@/features/recurring/types";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

const nameOf = ({ name, status }: { name: string; status: "ACTIVE" | "ARCHIVED" }) => (status === "ACTIVE" ? name : vi.transactions.archivedOption(name));

export function RuleIcon({ rule: { category } }: { rule: RecurringRule }) {
  return category ? <CategoryIcon icon={category.icon} color={category.color} /> : (
    <span aria-hidden className="flex size-9 shrink-0 items-center justify-center rounded-full border bg-surface text-muted-foreground">
      <ArrowLeftRight size={20} strokeWidth={1.5} />
    </span>
  );
}

/** Màu và dấu giống trang Giao dịch: chuyển tiền không phải thu hay chi nên không tô màu. */
export function RuleAmount({ rule: { type, amount }, className }: { rule: RecurringRule; className?: string }) {
  return (
    <Money
      value={type === "EXPENSE" ? `-${amount}` : amount}
      sign={type === "TRANSFER" ? "never" : "always"}
      className={cn("font-medium", type === "INCOME" && "text-income", type === "EXPENSE" && "text-expense", className)}
    />
  );
}

/** "Tiền mặt", hoặc "Ngân hàng → Tiền mặt" khi chuyển tiền. */
export const walletsOf = ({ wallet, toWallet }: RecurringRule) => (toWallet ? `${nameOf(wallet)} → ${nameOf(toWallet)}` : nameOf(wallet));
export const categoryOf = ({ category }: RecurringRule) => category && nameOf(category);

/** Đang chạy là bình thường nên không cần nhãn. */
export function RuleStatusBadge({ status }: { status: RecurringStatus }) {
  return status === "ACTIVE" ? null : <Badge>{vi.recurring.statuses[status]}</Badge>;
}
