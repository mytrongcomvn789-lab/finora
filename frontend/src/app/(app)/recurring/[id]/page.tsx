import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { RecurringDetailView } from "@/components/recurring/recurring-detail-view";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.recurring.detail };

export default async function RecurringRulePage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^[1-9]\d{0,14}$/.test(id)) notFound();
  return <RecurringDetailView id={Number(id)} />;
}
