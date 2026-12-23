import type { Metadata } from "next";
import { RecurringView } from "@/components/recurring/recurring-view";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.nav.recurring };

export default function RecurringPage() {
  return <RecurringView />;
}
