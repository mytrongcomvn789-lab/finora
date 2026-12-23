"use client";

import Link from "next/link";
import { ActionMenu } from "@/components/common/action-menu";
import { describeSchedule } from "@/features/recurring/schedule";
import type { RecurringRule } from "@/features/recurring/types";
import { useFormats } from "@/features/settings/formats";
import { formatRelativeDate } from "@/lib/date";
import { vi } from "@/messages/vi";
import { RuleAmount, RuleIcon, RuleStatusBadge, walletsOf } from "./rule-parts";
import { useRuleActions } from "./use-rule-actions";

const text = vi.recurring;

export function RecurringRuleRow({ rule }: { rule: RecurringRule }) {
  const { dateFormat } = useFormats();
  const { actions, dialog } = useRuleActions(rule);
  const { name, status, nextRunDate, frequency, startDate, mode } = rule;
  return (
    <li>
      <div className="relative flex items-start gap-3 rounded-2xl border bg-card py-4 pr-2 pl-4 shadow-card transition-colors duration-150 hover:bg-surface">
        <RuleIcon rule={rule} />
        <div className="min-w-0 flex-1 text-sm">
          <div className="flex flex-wrap items-baseline justify-between gap-x-4">
            {/* Lớp phủ của liên kết làm cả hàng bấm được; menu nằm trên lớp phủ này */}
            <Link href={`/recurring/${rule.id}`} className="min-w-0 font-medium wrap-break-word after:absolute after:inset-0 after:rounded-2xl">{name}</Link>
            <RuleAmount rule={rule} />
          </div>
          <div className="mt-1 flex flex-wrap items-baseline justify-between gap-x-4 gap-y-1 text-muted-foreground">
            <p className="min-w-0 wrap-break-word">{describeSchedule(frequency, startDate)} · {text.modes[mode]} · {walletsOf(rule)}</p>
            {status === "ACTIVE" && nextRunDate
              ? <p className="tabular-nums">{text.nextRun(formatRelativeDate(nextRunDate, dateFormat))}</p>
              : <RuleStatusBadge status={status} />}
          </div>
        </div>
        <ActionMenu label={vi.common.actionsFor(name)} actions={actions} className="relative z-1 -my-1 shrink-0" />
      </div>
      {dialog}
    </li>
  );
}
