"use client";

import Link from "next/link";
import { toast } from "sonner";
import { FormField } from "@/components/common/form-field";
import { SegmentedControl } from "@/components/common/segmented-control";
import { ErrorState, SkeletonBlock } from "@/components/common/states";
import { THEME_OPTIONS } from "@/components/common/theme-toggle";
import { WalletSelect } from "@/components/common/wallet-select";
import { buttonVariants } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Switch } from "@/components/ui/switch";
import { useSettings, useUpdateSettings } from "@/features/settings/queries";
import type { EditableSettings, NotificationGroup, Settings, ThemePreference } from "@/features/settings/types";
import { useWallets } from "@/features/wallets/queries";
import { type DateFormat, formatDate, todayInVietnam } from "@/lib/date";
import { formatMoney, type NumberFormat } from "@/lib/money";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

const text = vi.settings;
const SAMPLE_MONEY = "1250000.00";
const THEMES = THEME_OPTIONS.map(({ value, ...rest }) => ({ ...rest, value: value.toUpperCase() as ThemePreference }));
const NUMBER_FORMATS = (["DOT_GROUPING", "COMMA_GROUPING"] satisfies NumberFormat[]).map((value) => ({ value, label: formatMoney(SAMPLE_MONEY, { format: value }) }));
// Ngày 31 để nhìn là biết đâu là ngày, đâu là tháng
const DATE_FORMATS = (["DD_MM_YYYY", "YYYY_MM_DD"] satisfies DateFormat[]).map((value) => ({ value, label: formatDate("2026-12-31", value) }));
const GROUPS: NotificationGroup[] = ["BUDGET", "GOAL", "RECURRING"];

export function SettingsView() {
  const settings = useSettings();
  if (settings.isPending) {
    return <div className="flex max-w-3xl flex-col gap-6"><SkeletonBlock className="h-40" /><SkeletonBlock className="h-64" /><SkeletonBlock className="h-96" /></div>;
  }
  if (!settings.data) return <ErrorState message={settings.error?.message ?? vi.errors.unexpected} onRetry={() => settings.refetch()} />;
  return <SettingsCards settings={settings.data} />;
}

function SettingsCards({ settings }: { settings: Settings }) {
  const update = useUpdateSettings();
  // Dùng chung một id để bấm liên tiếp không xếp chồng nhiều thông báo
  const save = (changes: Partial<EditableSettings>) =>
    update.mutateAsync(changes).then(
      () => toast.success(text.saved, { id: "settings" }),
      (error: Error) => toast.error(error.message, { id: "settings" }),
    );
  const today = todayInVietnam();

  return (
    <div className="flex max-w-3xl flex-col gap-6">
      <Card title={text.appearance} description={text.appearanceHint}>
        <SegmentedControl label={vi.theme.label} options={THEMES} value={settings.theme} onChange={(theme) => save({ theme })} />
      </Card>

      <Card title={text.format}>
        <div className="flex flex-col gap-4">
          <Row label={text.date}>
            <SegmentedControl label={text.date} options={DATE_FORMATS} value={settings.dateFormat} onChange={(dateFormat) => save({ dateFormat })} />
          </Row>
          <Row label={text.money}>
            <SegmentedControl label={text.money} options={NUMBER_FORMATS} value={settings.numberFormat} onChange={(numberFormat) => save({ numberFormat })} />
          </Row>
          <p className="rounded-lg bg-background px-3 py-2 text-sm text-muted-foreground">
            {text.preview}{" "}
            <span className="font-medium text-foreground tabular-nums">
              {formatDate(today, settings.dateFormat)} · {formatMoney(SAMPLE_MONEY, { format: settings.numberFormat })}
            </span>
          </p>
        </div>
      </Card>

      <DefaultWalletCard value={settings.defaultWalletId} onChange={(defaultWalletId) => save({ defaultWalletId })} />

      <Card title={text.notifications} description={text.notificationsHint}>
        <ul className="divide-y">
          {GROUPS.map((group) => (
            <SwitchRow
              key={group}
              {...text.groups[group]}
              checked={settings.notifications[group]}
              onChange={(enabled) => save({ notifications: { ...settings.notifications, [group]: enabled } })}
            />
          ))}
          <SwitchRow {...text.groups.ACCOUNT} checked disabled />
        </ul>
      </Card>

      <Card title={text.info} description={text.infoHint}>
        <dl className="divide-y text-sm">
          <Info label={text.currency} value={text.vnd} />
          <Info label={text.language} value={text.vietnamese} />
          <Info label={text.timeZone} value={text.vietnamTime} />
          <Info label={text.budgetWarning} value={percent(settings.budgetWarningThreshold)} />
          <Info label={text.budgetExceeded} value={percent(settings.budgetExceededThreshold)} />
        </dl>
      </Card>

      <Link href="/categories" className={cn(buttonVariants({ variant: "link" }), "h-11 self-start px-0")}>{text.manageCategories} ›</Link>
    </div>
  );
}

function DefaultWalletCard({ value, onChange }: { value: number | null; onChange: (id: number | null) => void }) {
  const wallets = useWallets().data?.items ?? [];
  return (
    <Card title={text.transactions} description={text.transactionsHint}>
      <div className="max-w-md">
        <FormField label={text.defaultWallet}>
          {(control) => (
            <WalletSelect
              {...control}
              wallets={wallets}
              placeholder={text.noDefaultWallet}
              value={value ?? ""}
              onChange={(event) => onChange(event.target.value ? Number(event.target.value) : null)}
              className="max-md:h-11"
            />
          )}
        </FormField>
      </div>
    </Card>
  );
}

/** `"80.00"` → `80%` */
const percent = (value: string) => `${value.replace(/\.?0+$/, "")}%`;

function Row({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-2">
      <span aria-hidden className="text-sm font-medium">{label}</span>
      {children}
    </div>
  );
}

type SwitchRowProps = { label: string; hint: string; checked: boolean; disabled?: boolean; onChange?: (checked: boolean) => void };

function SwitchRow({ label, hint, checked, disabled, onChange }: SwitchRowProps) {
  return (
    <li>
      <label className={cn("flex min-h-11 items-center justify-between gap-4 py-3", !disabled && "cursor-pointer")}>
        <span className="text-sm">
          <span className="font-medium">{label}</span>
          <span className="block text-muted-foreground">{hint}</span>
        </span>
        <Switch checked={checked} disabled={disabled} onChange={(event) => onChange?.(event.target.checked)} />
      </label>
    </li>
  );
}

function Info({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex justify-between gap-4 py-3">
      <dt className="text-muted-foreground">{label}</dt>
      <dd className="text-right font-medium">{value}</dd>
    </div>
  );
}
