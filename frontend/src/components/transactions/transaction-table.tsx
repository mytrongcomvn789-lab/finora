"use client";

import { ArrowDownLeft, ArrowLeftRight, ArrowUpRight, Pencil, Scale, Trash2, type LucideIcon } from "lucide-react";
import { useRouter } from "next/navigation";
import { CategoryIcon } from "@/components/categories/category-icon";
import { ActionMenu } from "@/components/common/action-menu";
import { Money } from "@/components/common/money";
import { useFormats } from "@/features/settings/formats";
import { editPath } from "@/features/transactions/filters";
import type { Transaction, TransactionType } from "@/features/transactions/types";
import { formatRelativeDate } from "@/lib/date";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";
import { useDeleteWithUndo } from "./use-delete-with-undo";

const text = vi.transactions;
const ICONS: Record<TransactionType, LucideIcon> = { INCOME: ArrowDownLeft, EXPENSE: ArrowUpRight, TRANSFER: ArrowLeftRight, ADJUSTMENT: Scale };
/** Cột chỉ có từ `md`; dưới đó ví nằm dưới tên, ngày nằm dưới số tiền. */
const WIDE = "max-md:hidden";
const HEAD = "py-2 pr-4 text-left font-medium";

type TransactionTableProps = {
  items: Transaction[];
  /** Đang xem lịch sử của ví này: dấu số tiền tính theo ví, tiền vào là `+`, tiền ra là `−`. */
  walletId?: number;
  /** Trang quay về sau khi sửa. */
  returnTo: string;
};

export function TransactionTable({ items, walletId, returnTo }: TransactionTableProps) {
  const remove = useDeleteWithUndo();
  return (
    <table className="w-full text-sm md:table-fixed">
      <thead className="border-b text-xs tracking-wide text-muted-foreground uppercase max-md:sr-only">
        <tr>
          <th scope="col" className={HEAD}>{vi.nav.transactions}</th>
          <th scope="col" className={cn(HEAD, WIDE, "w-1/5")}>{walletId ? text.category : text.wallet}</th>
          <th scope="col" className={cn(HEAD, WIDE, "w-28")}>{text.date}</th>
          <th scope="col" className={cn(HEAD, "w-44 pr-0 text-right")}>{text.amount}</th>
          <th scope="col" className="w-11"><span className="sr-only">{text.actions}</span></th>
        </tr>
      </thead>
      <tbody className="divide-y">
        {items.map((transaction) => (
          <Row key={transaction.id} transaction={transaction} walletId={walletId} returnTo={returnTo} onDelete={() => remove(transaction.id)} />
        ))}
      </tbody>
    </table>
  );
}

type RowProps = { transaction: Transaction; walletId?: number; returnTo: string; onDelete: () => void };

function Row({ transaction, walletId, returnTo, onDelete }: RowProps) {
  const router = useRouter();
  const { dateFormat } = useFormats();
  const { id, type, category, wallet, toWallet, title, displayTitle, note, amount, isOpeningBalance } = transaction;
  const incoming = type === "INCOME" || (type === "TRANSFER" && toWallet?.id === walletId);
  const outgoing = type === "EXPENSE" || (type === "TRANSFER" && wallet.id === walletId);
  const date = formatRelativeDate(transaction.transactionDate, dateFormat);
  const wallets = toWallet ? `${wallet.name} → ${toWallet.name}` : wallet.name;
  const transfer = type === "TRANSFER" && (incoming ? text.transferFrom(wallet.name) : text.transferTo(toWallet?.name ?? ""));
  // Tên trống thì displayTitle đã là tên danh mục, không cần lặp lại
  const place = walletId ? transfer || (title && category?.name) : wallets;
  const TypeIcon = ICONS[type];
  return (
    <tr>
      {/* Trên điện thoại cột này lấy hết phần còn lại sau cột số tiền; max-w-0 để chữ dài không đẩy bảng rộng ra */}
      <td className="py-2.5 pr-3 max-md:w-full max-md:max-w-0 md:h-14 md:pr-4">
        <div className="flex items-center gap-3">
          {category ? <CategoryIcon icon={category.icon} color={category.color} /> : (
            <span aria-hidden className="flex size-9 shrink-0 items-center justify-center rounded-full border bg-surface text-muted-foreground">
              <TypeIcon size={20} strokeWidth={1.5} />
            </span>
          )}
          <div className="min-w-0">
            <p className="line-clamp-2 font-medium wrap-break-word md:line-clamp-1">{displayTitle}</p>
            {place && <p className="line-clamp-2 text-xs wrap-break-word text-muted-foreground md:hidden">{place}</p>}
            {!walletId && title && category && <p className={cn("truncate text-xs text-muted-foreground", WIDE)}>{category.name}</p>}
            {note && <p className="truncate text-xs text-muted-foreground">{note}</p>}
          </div>
        </div>
      </td>
      <td className={cn("truncate pr-4 text-muted-foreground", WIDE)}>{walletId ? transfer || category?.name : wallets}</td>
      <td className={cn("pr-4 whitespace-nowrap text-muted-foreground tabular-nums", WIDE)}>{date}</td>
      <td className="text-right whitespace-nowrap">
        <Money
          value={outgoing ? `-${amount}` : amount}
          sign={incoming || outgoing || type === "ADJUSTMENT" ? "always" : "never"}
          icon={TypeIcon}
          className={cn("font-medium", type === "INCOME" && "text-income", type === "EXPENSE" && "text-expense")}
        />
        <p className="text-xs text-muted-foreground tabular-nums md:hidden">{date}</p>
      </td>
      <td className="w-11">
        <ActionMenu
          label={vi.common.actionsFor(displayTitle)}
          actions={isOpeningBalance
            ? [{ label: text.editInWallet, icon: Pencil, onSelect: () => router.push(`/wallets/${wallet.id}`) }]
            : [
                { label: vi.common.edit, icon: Pencil, onSelect: () => router.push(editPath(id, returnTo)) },
                { label: vi.common.delete, icon: Trash2, danger: true, onSelect: onDelete },
              ]}
          className="max-md:-mr-2"
        />
      </td>
    </tr>
  );
}
