import { vi } from "@/messages/vi";

/** Ngày nghiệp vụ là chuỗi `yyyy-MM-dd` theo giờ Việt Nam; không đổi sang `Date` để tránh lệch ngày do múi giờ. */
export type DateFormat = "DD_MM_YYYY" | "YYYY_MM_DD";

const VIETNAM = "Asia/Ho_Chi_Minh";
const DAY_MS = 86_400_000;

const vietnamParts = new Intl.DateTimeFormat("en-US", {
  timeZone: VIETNAM,
  year: "numeric",
  month: "2-digit",
  day: "2-digit",
  hour: "2-digit",
  minute: "2-digit",
  hourCycle: "h23",
});

/** Hôm nay theo giờ Việt Nam, dạng `yyyy-MM-dd`, dù máy đang ở múi giờ nào. */
export function todayInVietnam(now: Date = new Date()): string {
  return toVietnam(now).date;
}

/** `"2026-12-21"` → `21/12/2026` */
export function formatDate(date: string, format: DateFormat = "DD_MM_YYYY"): string {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(date);
  if (!match) throw new Error(`Ngày không hợp lệ: ${date}`);
  const [, year, month, day] = match;
  return format === "DD_MM_YYYY" ? `${day}/${month}/${year}` : date;
}

/** `01/12/2026 – 31/12/2026`; cùng một ngày thì chỉ ghi một lần. */
export function formatRange(from: string, to: string, format?: DateFormat): string {
  return from === to ? formatDate(from, format) : `${formatDate(from, format)} – ${formatDate(to, format)}`;
}

/** "Hôm nay", "Hôm qua", hoặc ngày đầy đủ. */
export function formatRelativeDate(date: string, format?: DateFormat, today: string = todayInVietnam()): string {
  if (date === today) return vi.date.today;
  if (date === addDays(today, -1)) return vi.date.yesterday;
  return formatDate(date, format);
}

/** Thời điểm có múi giờ → `21/12/2026 09:15` theo giờ Việt Nam. */
export function formatDateTime(instant: string, format?: DateFormat): string {
  const { date, time } = toVietnam(new Date(instant));
  return `${formatDate(date, format)} ${time}`;
}

/** "Vừa xong", "5 phút trước", "3 giờ trước" trong ngày; "Hôm qua 09:15"; cũ hơn thì ngày giờ đầy đủ. */
export function formatRelativeTime(instant: string, format?: DateFormat, now: Date = new Date()): string {
  const { date, time } = toVietnam(new Date(instant));
  const today = todayInVietnam(now);
  // Đồng hồ máy chạy chậm hơn máy chủ thì ra số âm
  const minutes = Math.floor((now.getTime() - Date.parse(instant)) / 60_000);
  if (minutes < 1) return vi.date.justNow;
  if (minutes < 60) return vi.date.minutesAgo(minutes);
  if (date === today) return vi.date.hoursAgo(Math.floor(minutes / 60));
  if (date === addDays(today, -1)) return `${vi.date.yesterday} ${time}`;
  return formatDateTime(instant, format);
}

export function addDays(date: string, days: number): string {
  return new Date(Date.parse(`${date}T00:00:00Z`) + days * DAY_MS).toISOString().slice(0, 10);
}

/** Chuỗi `yyyy-MM-dd` là ngày có thật. */
export function isDate(text: string): boolean {
  return /^\d{4}-\d{2}-\d{2}$/.test(text) && !Number.isNaN(Date.parse(`${text}T00:00:00Z`)) && addDays(text, 0) === text;
}

/** Cùng ngày ở tháng khác; tháng đó ngắn hơn thì lấy ngày cuối tháng. */
export function addMonths(date: string, months: number): string {
  const [year, month, day] = date.split("-").map(Number);
  const lastDay = new Date(Date.UTC(year, month + months, 0));
  return `${lastDay.toISOString().slice(0, 8)}${String(Math.min(day, lastDay.getUTCDate())).padStart(2, "0")}`;
}

/** 0 là thứ Hai, 6 là Chủ nhật. */
export function weekdayOf(date: string): number {
  return (new Date(`${date}T00:00:00Z`).getUTCDay() + 6) % 7;
}

export type DateRange = { from?: string; to?: string };

/** Các khoảng thời gian chọn nhanh, tuần bắt đầu thứ Hai. */
export function dateRanges(today: string = todayInVietnam()) {
  const monthStart = `${today.slice(0, 8)}01`;
  return {
    today: { from: today, to: today },
    week: { from: addDays(today, -weekdayOf(today)), to: today },
    month: { from: monthStart, to: today },
    lastMonth: { from: addMonths(monthStart, -1), to: addDays(monthStart, -1) },
  } satisfies Record<string, DateRange>;
}

function toVietnam(moment: Date) {
  const parts = Object.fromEntries(vietnamParts.formatToParts(moment).map(({ type, value }) => [type, value]));
  return { date: `${parts.year}-${parts.month}-${parts.day}`, time: `${parts.hour}:${parts.minute}` };
}
