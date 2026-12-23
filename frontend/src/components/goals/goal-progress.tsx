import { Ban, Check } from "lucide-react";
import { Money } from "@/components/common/money";
import { ProgressBar } from "@/components/common/progress-bar";
import { isZero } from "@/lib/money";
import { Badge } from "@/components/ui/badge";
import type { Goal } from "@/features/goals/types";
import { vi } from "@/messages/vi";

const text = vi.goals;

/** Đang thực hiện là trạng thái bình thường nên không cần nhãn. */
export function GoalStatusBadge({ status }: Pick<Goal, "status">) {
  if (status === "IN_PROGRESS") return null;
  const Icon = status === "COMPLETED" ? Check : Ban;
  return (
    <Badge variant={status === "COMPLETED" ? "accent" : "neutral"}>
      <Icon aria-hidden size={12} strokeWidth={1.5} />
      {text.statuses[status]}
    </Badge>
  );
}

/** Đang có, thanh tiến độ và phần còn thiếu. */
export function GoalProgress({ goal, large = false }: { goal: Goal; large?: boolean }) {
  const { name, currentAmount, targetAmount, remainingAmount, progressPercent } = goal;
  return (
    <div className="flex flex-col gap-3">
      <p className="flex flex-wrap items-baseline gap-x-2">
        <span className="sr-only">{text.current}</span>
        <Money value={currentAmount} className={large ? "text-3xl font-light md:text-4xl" : "text-xl font-medium"} />
        <span className="text-sm text-muted-foreground">/ <Money value={targetAmount} /></span>
      </p>
      {/* Bỏ chữ số thập phân cuối thay vì để làm tròn: 99,99% không được hiện thành 100% */}
      <ProgressBar label={text.progressOf(name)} percent={progressPercent.slice(0, -1)} describe={text.reached} />
      <p className="flex justify-between gap-3 text-sm">
        <span className="text-muted-foreground">{isZero(remainingAmount) ? text.enough : text.remaining}</span>
        {!isZero(remainingAmount) && <Money value={remainingAmount} className="font-medium" />}
      </p>
    </div>
  );
}
