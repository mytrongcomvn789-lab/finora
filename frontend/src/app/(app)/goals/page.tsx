import type { Metadata } from "next";
import { GoalsView } from "@/components/goals/goals-view";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.nav.goals };

export default function GoalsPage() {
  return <GoalsView />;
}
