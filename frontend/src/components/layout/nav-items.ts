import {
  ArrowLeftRight, Bell, ChartColumn, ChartPie, CircleUserRound, LayoutDashboard, PiggyBank, Repeat, Settings, Tags, Wallet,
  type LucideIcon,
} from "lucide-react";
import { vi } from "@/messages/vi";

export type NavItem = { href: string; label: string; icon: LucideIcon };

const item = (href: string, label: string, icon: LucideIcon): NavItem => ({ href, label, icon });

export const NAV = {
  dashboard: item("/dashboard", vi.nav.dashboard, LayoutDashboard),
  transactions: item("/transactions", vi.nav.transactions, ArrowLeftRight),
  wallets: item("/wallets", vi.nav.wallets, Wallet),
  budgets: item("/budgets", vi.nav.budgets, ChartPie),
  goals: item("/goals", vi.nav.goals, PiggyBank),
  recurring: item("/recurring", vi.nav.recurring, Repeat),
  reports: item("/reports", vi.nav.reports, ChartColumn),
  notifications: item("/notifications", vi.nav.notifications, Bell),
  settings: item("/settings", vi.nav.settings, Settings),
  categories: item("/categories", vi.nav.categories, Tags),
  profile: item("/profile", vi.nav.profile, CircleUserRound),
};

/** 9 mục chính theo PRD §22. */
export const MAIN_NAV = [
  NAV.dashboard, NAV.transactions, NAV.wallets, NAV.budgets, NAV.goals, NAV.recurring, NAV.reports, NAV.notifications, NAV.settings,
];

/** Các mục không có chỗ trên thanh điều hướng dưới. */
export const MOBILE_MENU_NAV = [
  NAV.wallets, NAV.goals, NAV.recurring, NAV.reports, NAV.notifications, NAV.settings, NAV.categories, NAV.profile,
];

/** Trang con cũng tính là đang ở mục cha: `/wallets/7` thuộc `/wallets`. */
export function isActive(pathname: string, href: string): boolean {
  return pathname === href || pathname.startsWith(`${href}/`);
}

export function sectionTitle(pathname: string): string | undefined {
  return Object.values(NAV).find(({ href }) => isActive(pathname, href))?.label;
}
