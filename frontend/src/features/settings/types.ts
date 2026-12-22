import type { DateFormat } from "@/lib/date";
import type { NumberFormat } from "@/lib/money";

export type ThemePreference = "LIGHT" | "DARK" | "SYSTEM";
/** Nhóm người dùng tắt được; `ACCOUNT` luôn bật. */
export type NotificationGroup = "BUDGET" | "GOAL" | "RECURRING";

export type EditableSettings = {
  theme: ThemePreference;
  dateFormat: DateFormat;
  numberFormat: NumberFormat;
  defaultWalletId: number | null;
  notifications: Record<NotificationGroup, boolean>;
};

export type Settings = EditableSettings & {
  budgetWarningThreshold: string;
  budgetExceededThreshold: string;
  currency: string;
  language: string;
  timeZone: string;
};
