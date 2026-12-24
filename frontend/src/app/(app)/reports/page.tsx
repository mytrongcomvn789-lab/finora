import type { Metadata } from "next";
import { Suspense } from "react";
import { SkeletonBlock } from "@/components/common/states";
import { PageHeader } from "@/components/layout/page-header";
import { ReportsView } from "@/components/reports/reports-view";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.nav.reports };

export default function ReportsPage() {
  return (
    <>
      <PageHeader title={vi.nav.reports} titleInTopbar />
      <Suspense fallback={<SkeletonBlock className="h-96" />}><ReportsView /></Suspense>
    </>
  );
}
