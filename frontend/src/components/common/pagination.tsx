import { ChevronLeft, ChevronRight } from "lucide-react";
import { Button } from "@/components/ui/button";
import type { PageResponse } from "@/lib/page";
import { vi } from "@/messages/vi";

type PaginationProps = { page: Pick<PageResponse<unknown>, "page" | "totalPages">; onChange: (page: number) => void };

/** Trang đếm từ 0 như API. Chỉ có một trang thì không hiện gì. */
export function Pagination({ page: { page, totalPages }, onChange }: PaginationProps) {
  if (totalPages <= 1 && page === 0) return null;
  return (
    <nav aria-label={vi.common.pagination} className="flex items-center justify-between gap-4 border-t pt-3">
      <Button variant="ghost" aria-label={vi.common.previousPage} disabled={page === 0} onClick={() => onChange(page - 1)} className="size-11 px-0">
        <ChevronLeft aria-hidden size={20} strokeWidth={1.5} />
      </Button>
      <span aria-live="polite" className="text-sm text-muted-foreground tabular-nums">{vi.common.pageOf(page + 1, totalPages)}</span>
      <Button variant="ghost" aria-label={vi.common.nextPage} disabled={page + 1 >= totalPages} onClick={() => onChange(page + 1)} className="size-11 px-0">
        <ChevronRight aria-hidden size={20} strokeWidth={1.5} />
      </Button>
    </nav>
  );
}
