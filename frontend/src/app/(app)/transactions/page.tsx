import type { Metadata } from "next";
import { Suspense } from "react";
import { SkeletonBlock } from "@/components/common/states";
import { PageHeader } from "@/components/layout/page-header";
import { TransactionsView } from "@/components/transactions/transactions-view";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.nav.transactions };

export default function TransactionsPage() {
  return (
    <>
      {/* Nút "Thêm giao dịch" đã có trên topbar và thanh điều hướng dưới */}
      <PageHeader title={vi.nav.transactions} titleInTopbar />
      <Suspense fallback={<SkeletonBlock className="h-96" />}><TransactionsView /></Suspense>
    </>
  );
}
