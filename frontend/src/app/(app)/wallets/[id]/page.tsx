import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { WalletDetailView } from "@/components/wallets/wallet-detail-view";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.wallets.detail };

export default async function WalletPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^[1-9]\d{0,14}$/.test(id)) notFound();
  return <WalletDetailView id={Number(id)} />;
}
