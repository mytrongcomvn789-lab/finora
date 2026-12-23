import { useEffect } from "react";
import type { PageResponse } from "./page";

/** Xoá hết mục của trang cuối, hoặc mở liên kết cũ, thì trang đang xem không còn nữa: lùi về trang cuối đang có. */
export function usePageInRange(data: PageResponse<unknown> | undefined, page: number, onChange: (page: number) => void) {
  const lastPage = data ? Math.max(data.totalPages - 1, 0) : null;
  const gone = lastPage !== null && page > lastPage;
  useEffect(() => {
    if (gone) onChange(lastPage);
  }, [gone, lastPage, onChange]);
}
