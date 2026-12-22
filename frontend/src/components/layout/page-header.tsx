import { cn } from "@/lib/utils";

type PageHeaderProps = {
  title: string;
  description?: string;
  /** Tên trang trùng với tên trên topbar: chỉ hiện ở màn hình lớn để không lặp chữ, trình đọc màn hình vẫn đọc được. */
  titleInTopbar?: boolean;
  actions?: React.ReactNode;
};

export function PageHeader({ title, description, titleInTopbar = false, actions }: PageHeaderProps) {
  return (
    <div className="mb-6 flex flex-wrap items-start justify-between gap-4">
      <div>
        <h1 className={cn("text-2xl font-semibold tracking-tight", titleInTopbar && "max-lg:sr-only")}>{title}</h1>
        {description && <p className="mt-1 text-sm text-muted-foreground">{description}</p>}
      </div>
      {actions && <div className="flex flex-wrap gap-2">{actions}</div>}
    </div>
  );
}
