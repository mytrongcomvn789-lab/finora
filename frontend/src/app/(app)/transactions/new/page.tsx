import type { Metadata } from "next";
import { Suspense } from "react";
import { PageHeader } from "@/components/layout/page-header";
import { FormSkeleton, NewTransactionView } from "@/components/transactions/transaction-form-view";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.nav.addTransaction };

export default function NewTransactionPage() {
  return (
    <>
      <PageHeader title={vi.nav.addTransaction} />
      <Suspense fallback={<FormSkeleton />}><NewTransactionView /></Suspense>
    </>
  );
}
