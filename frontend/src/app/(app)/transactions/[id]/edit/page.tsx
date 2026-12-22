import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { PageHeader } from "@/components/layout/page-header";
import { EditTransactionView, FormSkeleton } from "@/components/transactions/transaction-form-view";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.transactions.editTitle };

export default async function EditTransactionPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^[1-9]\d{0,14}$/.test(id)) notFound();
  return (
    <>
      <PageHeader title={vi.transactions.editTitle} />
      <Suspense fallback={<FormSkeleton />}><EditTransactionView id={Number(id)} /></Suspense>
    </>
  );
}
