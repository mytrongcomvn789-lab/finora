"use client";

import { CalendarDays, ChevronRight, PiggyBank } from "lucide-react";
import Link from "next/link";
import type { Goal } from "@/features/goals/types";
import { useFormats } from "@/features/settings/formats";
import { formatDate } from "@/lib/date";
import { vi } from "@/messages/vi";
import { GoalProgress, GoalStatusBadge } from "./goal-progress";

export function GoalCard({ goal }: { goal: Goal }) {
  const { dateFormat } = useFormats();
  return (
    <Link
      href={`/goals/${goal.id}`}
      className="flex h-full flex-col gap-4 rounded-2xl border bg-card p-5 shadow-card transition-colors duration-150 hover:bg-surface"
    >
      <div className="flex items-center gap-3">
        <span aria-hidden className="flex size-10 shrink-0 items-center justify-center rounded-full bg-accent-soft text-accent-text">
          <PiggyBank size={20} strokeWidth={1.5} />
        </span>
        <p className="min-w-0 flex-1 truncate font-medium">{goal.name}</p>
        <GoalStatusBadge status={goal.status} />
        <ChevronRight aria-hidden size={16} strokeWidth={1.5} className="shrink-0 text-muted-foreground" />
      </div>
      <GoalProgress goal={goal} />
      <p className="mt-auto flex items-center gap-1.5 text-sm text-muted-foreground tabular-nums">
        <CalendarDays aria-hidden size={16} strokeWidth={1.5} className="shrink-0" />
        {goal.targetDate ? vi.goals.targetOn(formatDate(goal.targetDate, dateFormat)) : vi.goals.noTargetDate}
      </p>
    </Link>
  );
}
