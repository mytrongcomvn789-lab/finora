"use client";

import { Select } from "@/components/ui/select";
import { useFormats } from "@/features/settings/formats";
import type { Wallet } from "@/features/wallets/types";
import { formatMoney } from "@/lib/money";
import { vi } from "@/messages/vi";

type WalletSelectProps = Omit<React.ComponentProps<"select">, "children"> & {
  wallets: Wallet[];
  /** Ví đang được chọn từ trước: vẫn hiện dù đã lưu trữ. */
  keep?: number | null;
  placeholder?: string;
};

/** Chọn ví đang hoạt động, kèm số dư. */
export function WalletSelect({ wallets, keep, placeholder = vi.transactions.chooseWallet, ...props }: WalletSelectProps) {
  const { numberFormat } = useFormats();
  return (
    <Select {...props}>
      <option value="">{placeholder}</option>
      {wallets.filter(({ id, status }) => status === "ACTIVE" || id === keep).map((wallet) => (
        <option key={wallet.id} value={wallet.id}>
          {wallet.status === "ACTIVE" ? wallet.name : vi.transactions.archivedOption(wallet.name)} · {formatMoney(wallet.currentBalance, { format: numberFormat })}
        </option>
      ))}
    </Select>
  );
}
