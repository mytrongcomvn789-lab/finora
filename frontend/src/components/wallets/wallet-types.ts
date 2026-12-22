import { Banknote, CircleEllipsis, Landmark, PiggyBank, Smartphone, type LucideIcon } from "lucide-react";
import type { WalletType } from "@/features/wallets/types";

export const WALLET_ICONS: Record<WalletType, LucideIcon> = {
  CASH: Banknote,
  BANK: Landmark,
  E_WALLET: Smartphone,
  SAVINGS: PiggyBank,
  OTHER: CircleEllipsis,
};
