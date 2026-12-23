"use client";

import { Calendar, ChevronLeft, ChevronRight } from "lucide-react";
import { useId, useLayoutEffect, useRef, useState } from "react";
import { Button, buttonVariants } from "@/components/ui/button";
import { popoverClass } from "@/components/ui/popover";
import { useFormats } from "@/features/settings/formats";
import { addDays, addMonths, formatDate, formatRelativeDate, todayInVietnam, weekdayOf } from "@/lib/date";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

type DatePickerProps = {
  /** Đọc cùng giá trị cho trình đọc màn hình. */
  label: string;
  /** `yyyy-MM-dd`, hoặc rỗng khi chưa chọn. */
  value: string;
  onChange: (date: string) => void;
  min?: string;
  /** Mặc định là hôm nay: giao dịch không có ngày trong tương lai. */
  max?: string;
  className?: string;
} & Pick<React.ComponentProps<"button">, "id" | "aria-invalid" | "aria-describedby" | "ref" | "onBlur">;

const KEYS: Record<string, (date: string) => string> = {
  ArrowLeft: (date) => addDays(date, -1),
  ArrowRight: (date) => addDays(date, 1),
  ArrowUp: (date) => addDays(date, -7),
  ArrowDown: (date) => addDays(date, 7),
  PageUp: (date) => addMonths(date, -1),
  PageDown: (date) => addMonths(date, 1),
};

export function DatePicker({ label, value, onChange, min, max = todayInVietnam(), className, ...button }: DatePickerProps) {
  const id = useId();
  const popover = useRef<HTMLDivElement>(null);
  const days = useRef<HTMLDivElement>(null);
  const { dateFormat } = useFormats();
  const clamp = (date: string) => (date > max ? max : min && date < min ? min : date);
  const initial = value || clamp(todayInVietnam());
  /** Ngày đang được trỏ tới bằng bàn phím; tháng đang xem là tháng của ngày này. Là object để đặt lại cùng ngày vẫn vẽ lại và chuyển focus. */
  const [{ cursor }, setCursor] = useState({ cursor: initial });
  const moveFocus = useRef(false);
  useLayoutEffect(() => {
    if (!moveFocus.current) return;
    moveFocus.current = false;
    days.current?.querySelector<HTMLElement>('[tabindex="0"]')?.focus();
  });

  const go = (date: string, focus: boolean) => {
    moveFocus.current = focus;
    setCursor({ cursor: clamp(date) });
  };
  const first = `${cursor.slice(0, 8)}01`;
  const next = addMonths(first, 1);
  const length = Number(addDays(next, -1).slice(8));
  const relative = value && formatRelativeDate(value, dateFormat);
  const full = value && formatDate(value, dateFormat);
  const shown = !value ? vi.date.choose : relative === full ? full : `${relative}, ${full}`;

  return (
    <>
      <button
        {...button}
        type="button"
        popoverTarget={id}
        aria-label={`${label}: ${shown}`}
        className={cn(
          "flex h-10 w-full cursor-pointer items-center gap-2 rounded-lg border border-input bg-card px-3 text-left text-base whitespace-nowrap tabular-nums transition-colors duration-150 max-md:h-11 md:text-sm",
          "hover:bg-surface aria-invalid:border-expense",
          !value && "text-muted-foreground",
          className,
        )}
      >
        <Calendar aria-hidden size={16} strokeWidth={1.5} className="shrink-0 text-muted-foreground" />
        <span className="truncate">{shown}</span>
      </button>
      <div
        ref={popover}
        id={id}
        popover="auto"
        role="dialog"
        aria-label={label}
        onToggle={(event) => event.newState === "open" && go(initial, true)}
        className={popoverClass("start", "p-3")}
      >
        <div className="flex items-center justify-between">
          <Button variant="ghost" aria-label={vi.date.previousMonth} disabled={!!min && first <= min} onClick={() => go(addMonths(cursor, -1), false)} className="size-11 px-0">
            <ChevronLeft aria-hidden size={20} strokeWidth={1.5} />
          </Button>
          <span aria-live="polite" className="text-sm font-medium">{vi.date.monthOf(Number(first.slice(5, 7)), Number(first.slice(0, 4)))}</span>
          <Button variant="ghost" aria-label={vi.date.nextMonth} disabled={next > max} onClick={() => go(addMonths(cursor, 1), false)} className="size-11 px-0">
            <ChevronRight aria-hidden size={20} strokeWidth={1.5} />
          </Button>
        </div>
        <div aria-hidden className="grid grid-cols-7 text-center text-xs text-muted-foreground">
          {vi.date.weekdays.map((weekday) => <span key={weekday} className="py-1">{weekday}</span>)}
        </div>
        <div
          ref={days}
          className="grid grid-cols-7"
          onKeyDown={(event) => {
            const move = KEYS[event.key];
            if (!move) return;
            event.preventDefault();
            go(move(cursor), true);
          }}
        >
          {Array.from({ length }, (_, index) => addDays(first, index)).map((date, index) => (
            <button
              key={date}
              type="button"
              tabIndex={date === cursor ? 0 : -1}
              disabled={date !== clamp(date)}
              aria-label={formatDate(date, dateFormat)}
              aria-pressed={date === value}
              aria-current={date === todayInVietnam() ? "date" : undefined}
              style={index === 0 ? { gridColumnStart: weekdayOf(date) + 1 } : undefined}
              onClick={() => {
                onChange(date);
                popover.current?.hidePopover();
              }}
              className={cn(
                buttonVariants({ variant: "ghost" }),
                "size-11 px-0 font-normal tabular-nums aria-[current=date]:font-semibold not-aria-pressed:aria-[current=date]:text-accent-text",
                "aria-pressed:bg-accent-solid aria-pressed:text-white aria-pressed:hover:bg-accent-hover",
              )}
            >
              {index + 1}
            </button>
          ))}
        </div>
      </div>
    </>
  );
}
