/** Response phân trang chung (API_SPECIFICATION.md §1.4). `page` đếm từ 0. */
export type PageResponse<T> = { items: T[]; page: number; size: number; totalElements: number; totalPages: number };
