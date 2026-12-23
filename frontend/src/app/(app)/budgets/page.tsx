import type { Metadata } from "next";
import { BudgetsView } from "@/components/budgets/budgets-view";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.nav.budgets };

export default function BudgetsPage() {
  return <BudgetsView />;
}
