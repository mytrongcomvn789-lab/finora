import type { UseQueryResult } from "@tanstack/react-query";
import { ErrorState, SkeletonBlock } from "@/components/common/states";
import { cn } from "@/lib/utils";
import { vi } from "@/messages/vi";

/** Trạng thái tải và lỗi chung của các báo cáo. Đổi bộ lọc thì số cũ mờ đi cho tới khi có số mới. */
export function ReportResult<T>({ report: { data, error, isPending, isPlaceholderData, refetch }, children }: { report: UseQueryResult<T>; children: (data: T) => React.ReactNode }) {
  if (isPending) return <LoadingReport />;
  // Lỗi của bộ lọc mới thì không để lại số của bộ lọc cũ
  if (error || !data) return <ErrorState message={error?.message ?? vi.errors.unexpected} onRetry={() => refetch()} />;
  return (
    <div aria-busy={isPlaceholderData} className={cn("flex flex-col gap-4 transition-opacity duration-150 md:gap-6", isPlaceholderData && "opacity-60")}>
      {children(data)}
    </div>
  );
}

export function LoadingReport() {
  return (
    <div className="flex flex-col gap-4 md:gap-6">
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3 md:gap-6">{[1, 2, 3].map((key) => <SkeletonBlock key={key} className="h-28" />)}</div>
      <SkeletonBlock className="h-96" />
    </div>
  );
}
