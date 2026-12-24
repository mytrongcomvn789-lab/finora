import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

type BlockProps = { label: string; width?: keyof typeof WIDTH; height?: keyof typeof HEIGHT };

const WIDTH = {
  full: "md:col-span-12",
  twoThirds: "md:col-span-12 lg:col-span-8",
  half: "md:col-span-6",
  third: "md:col-span-6 lg:col-span-4",
  quarter: "md:col-span-6 lg:col-span-3",
};
const HEIGHT = { sm: "min-h-16", md: "min-h-28", lg: "min-h-56" };

export function WireframeBadge() {
  return (
    <span className="rounded-full bg-accent-soft px-2.5 py-0.5 text-xs font-medium text-accent-text">{vi.wireframe.badge}</span>
  );
}

export function WireframeBlock({ label, width = "full", height = "md" }: BlockProps) {
  return (
    <div className={cn("flex flex-col justify-center gap-1 rounded-2xl border border-dashed bg-surface p-4", WIDTH[width], HEIGHT[height])}>
      <p className="text-sm font-medium">{label}</p>
    </div>
  );
}
