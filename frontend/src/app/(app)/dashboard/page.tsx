import type { Metadata } from "next";
import { Suspense } from "react";
import { SkeletonBlock } from "@/components/common/states";
import { DashboardView } from "@/components/dashboard/dashboard-view";
import { PageHeader } from "@/components/layout/page-header";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.nav.dashboard };

export default function DashboardPage() {
  return (
    <>
      <PageHeader title={vi.nav.dashboard} titleInTopbar />
      <Suspense fallback={<SkeletonBlock className="h-96" />}><DashboardView /></Suspense>
    </>
  );
}
