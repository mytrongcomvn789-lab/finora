import type { Metadata } from "next";
import { MessagePage } from "@/components/common/message-page";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.errors.notFoundTitle };

export default function NotFound() {
  return <main><MessagePage title={vi.errors.notFoundTitle} description={vi.errors.notFound} /></main>;
}
