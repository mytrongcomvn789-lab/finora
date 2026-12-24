import { type InvalidateOptions, type InvalidateQueryFilters, QueryClient, type QueryKey } from "@tanstack/react-query";
import { ApiError } from "./api-client";

/**
 * Thư viện dùng lại lần tải đầu còn dở thay vì tải mới. Lần tải đó có thể đã đọc số liệu trước khi thay đổi được lưu,
 * nên phải huỷ rồi mới tải lại; nếu không trang giữ số liệu cũ tới lần làm mới sau.
 */
class AppQueryClient extends QueryClient {
  override async invalidateQueries<TKey extends QueryKey = QueryKey>(filters?: InvalidateQueryFilters<TKey>, options?: InvalidateOptions) {
    if (filters?.refetchType !== "none") {
      const firstLoads = this.getQueryCache().findAll(filters).filter(({ state }) => state.status === "pending" && state.fetchStatus !== "idle");
      if (firstLoads.length > 0) await Promise.all(firstLoads.map((query) => query.cancel({ revert: true })));
    }
    return super.invalidateQueries(filters, options);
  }
}

export function createQueryClient() {
  return new AppQueryClient({
    defaultOptions: {
      queries: {
        staleTime: 30_000,
        // Lỗi 4xx có thử lại cũng vậy; chỉ thử lại khi mất mạng hoặc máy chủ lỗi
        retry: (failures, error) =>
          failures < 2 && !(error instanceof ApiError && error.status >= 400 && error.status < 500),
      },
    },
  });
}
