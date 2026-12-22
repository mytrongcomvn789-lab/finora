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

export function addDays(date: string, days: number): string {
  return new Date(Date.parse(`${date}T00:00:00Z`) + days * DAY_MS).toISOString().slice(0, 10);
}

function toVietnam(moment: Date) {
  const parts = Object.fromEntries(vietnamParts.formatToParts(moment).map(({ type, value }) => [type, value]));
  return { date: `${parts.year}-${parts.month}-${parts.day}`, time: `${parts.hour}:${parts.minute}` };
}
