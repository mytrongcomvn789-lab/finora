import { useId } from "react";
import { cn } from "@/lib/utils";

type CardProps = { title: string; description?: string; className?: string; children: React.ReactNode };

export function Card({ title, description, className, children }: CardProps) {
  const id = useId();
  return (
    <section aria-labelledby={id} className={cn("rounded-2xl border bg-card p-5 shadow-card md:p-6", className)}>
      <h2 id={id} className="text-lg font-medium">{title}</h2>
      {description && <p className="mt-1 text-sm text-muted-foreground">{description}</p>}
      <div className="mt-4">{children}</div>
    </section>
  );
}
