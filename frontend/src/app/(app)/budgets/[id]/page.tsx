import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { BudgetDetailView } from "@/components/budgets/budget-detail-view";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.budgets.detail };

export default async function BudgetPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^[1-9]\d{0,14}$/.test(id)) notFound();
  return <BudgetDetailView id={Number(id)} />;
}
