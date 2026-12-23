import type { Metadata } from "next";
import { Suspense } from "react";
import { SkeletonBlock } from "@/components/common/states";
import { PageHeader } from "@/components/layout/page-header";
import { NotificationsView } from "@/components/notifications/notifications-view";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.nav.notifications };

export default function NotificationsPage() {
  return (
    <>
      <PageHeader title={vi.nav.notifications} titleInTopbar />
      <Suspense fallback={<SkeletonBlock className="h-96" />}><NotificationsView /></Suspense>
    </>
  );
}
