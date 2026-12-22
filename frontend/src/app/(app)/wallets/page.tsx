import type { Metadata } from "next";
import { WalletsView } from "@/components/wallets/wallets-view";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.nav.wallets };

export default function WalletsPage() {
  return <WalletsView />;
}
