"use client";

import { Select } from "@/components/ui/select";
import { useCategories } from "@/features/categories/queries";
import { useWallets } from "@/features/wallets/queries";
import { vi } from "@/messages/vi";

const text = vi.transactions;
const optionLabel = ({ name, status }: { name: string; status: string }) => (status === "ARCHIVED" ? text.archivedOption(name) : name);
const toId = (value: string) => (value ? Number(value) : undefined);

type FilterProps = { value: number | undefined; onChange: (id: number | undefined) => void };

/** Lọc theo ví, gồm cả ví đã lưu trữ. `required`: phải chọn một ví, không có "Mọi ví". */
export function WalletFilter({ value, onChange, required = false }: FilterProps & { required?: boolean }) {
  const wallets = useWallets().data?.items ?? [];
  return (
    <Select aria-label={text.wallet} value={value ?? ""} onChange={(event) => onChange(toId(event.target.value))} className="max-md:h-11">
      {!required && <option value="">{text.allWallets}</option>}
      {wallets.map((wallet) => <option key={wallet.id} value={wallet.id}>{optionLabel(wallet)}</option>)}
    </Select>
  );
}

/** Lọc theo danh mục, gồm cả danh mục đã lưu trữ. `type`: chỉ hiện danh mục thu hoặc chi. */
export function CategoryFilter({ value, onChange, type: only }: FilterProps & { type?: "INCOME" | "EXPENSE" }) {
  const categories = useCategories().data ?? [];
  return (
    <Select aria-label={text.category} value={value ?? ""} onChange={(event) => onChange(toId(event.target.value))} className="max-md:h-11">
      <option value="">{text.allCategories}</option>
      {(["EXPENSE", "INCOME"] as const).filter((type) => !only || type === only).map((type) => (
        <optgroup key={type} label={vi.categories.types[type]}>
          {categories.filter((category) => category.type === type).map((category) => <option key={category.id} value={category.id}>{optionLabel(category)}</option>)}
        </optgroup>
      ))}
    </Select>
  );
}
