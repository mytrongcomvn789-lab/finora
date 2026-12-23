import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { GoalDetailView } from "@/components/goals/goal-detail-view";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.goals.detail };

export default async function GoalPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^[1-9]\d{0,14}$/.test(id)) notFound();
  return <GoalDetailView id={Number(id)} />;
}
