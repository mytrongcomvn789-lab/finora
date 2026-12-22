import { useId } from "react";

type ControlProps = { id: string; "aria-invalid": boolean; "aria-describedby": string | undefined };

type FormFieldProps = {
  label: string;
  hint?: string;
  error?: string;
  /** Nhận các thuộc tính nối ô nhập với nhãn, gợi ý và lỗi. */
  children: (control: ControlProps) => React.ReactNode;
};

export function FormField({ label, hint, error, children }: FormFieldProps) {
  const id = useId();
  const messageId = `${id}-message`;
  const message = error ?? hint;
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={id} className="text-sm font-medium">{label}</label>
      {children({ id, "aria-invalid": !!error, "aria-describedby": message ? messageId : undefined })}
      {message && (
        <p id={messageId} className={error ? "text-sm text-expense" : "text-sm text-muted-foreground"}>{message}</p>
      )}
    </div>
  );
}

/** Thông báo thành công hoặc hướng dẫn bước tiếp theo. */
export function FormNotice({ children }: { children: React.ReactNode }) {
  return <p role="status" className="rounded-lg bg-accent-soft px-3 py-2 text-sm text-accent-text">{children}</p>;
}

/** Lỗi chung của cả form. */
export function FormAlert({ children }: { children?: React.ReactNode }) {
  return children ? (
    <p role="alert" className="rounded-lg bg-expense-soft px-3 py-2 text-sm text-expense-on-soft">{children}</p>
  ) : null;
}
