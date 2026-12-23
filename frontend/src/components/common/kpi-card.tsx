import type { LucideIcon } from "lucide-react";
import { cn } from "@/lib/utils";
import { Money } from "./money";

type KpiCardProps = { label: string; value: string; hint?: string; icon?: LucideIcon; /** Thêm dấu `+` khi dương. */ signed?: boolean; className?: string };

export function KpiCard({ label, value, hint, icon: Icon, signed = false, className }: KpiCardProps) {
  return (
    <section aria-label={label} className="min-w-0 rounded-2xl border bg-card p-5 shadow-card">
      <p className="flex items-center gap-2 text-sm text-muted-foreground">
        {Icon && <Icon aria-hidden size={16} strokeWidth={1.5} className={className} />}
        {label}
      </p>
      <Money value={value} sign={signed ? "always" : "auto"} className={cn("mt-2 text-2xl font-light tracking-tight", className)} />
      {hint && <p className="mt-1 text-xs text-muted-foreground">{hint}</p>}
    </section>
  );
}
