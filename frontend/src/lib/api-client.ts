import { vi } from "@/messages/vi";

const BASE_PATH = "/api/v1";
const CSRF_COOKIE = "XSRF-TOKEN";
const CSRF_HEADER = "X-XSRF-TOKEN";

export type FieldProblem = { field: string | null; code: string; message: string };

/** Lỗi gọi API. `message` là tiếng Việt, hiển thị được cho người dùng. */
export class ApiError extends Error {
  override readonly name = "ApiError";

  constructor(
    /** Mã HTTP; 0 khi không kết nối được. */
    readonly status: number,
    /** Mã trong API_SPECIFICATION.md §2.3, hoặc NETWORK_ERROR / UNEXPECTED_RESPONSE do client tự đặt. */
    readonly code: string,
    message: string,
    readonly errors: FieldProblem[] = [],
    readonly traceId: string | null = null,
  ) {
    super(message);
  }
}

type QueryValue = string | number | boolean | null | undefined;
type Method = "GET" | "POST" | "PUT" | "PATCH" | "DELETE";

export type RequestOptions = {
  /** Mảng được lặp tên: `type=INCOME&type=EXPENSE`; null và undefined bị bỏ qua. */
  query?: Record<string, QueryValue | readonly QueryValue[]>;
  signal?: AbortSignal;
};

/** Phiên hết hạn: về trang đăng nhập, xong thì quay lại trang đang mở. */
let onUnauthenticated = () => {
  const next = window.location.pathname + window.location.search;
  // Tải lại cả trang (không dùng router) để xoá hết dữ liệu phiên cũ còn trong bộ nhớ
  // eslint-disable-next-line @next/next/no-location-assign-relative-destination
  window.location.assign(`/login?next=${encodeURIComponent(next)}`);
};

export function setUnauthenticatedHandler(handler: () => void) {
  onUnauthenticated = handler;
}

export const api = {
  get: <T>(path: string, options?: RequestOptions) => request<T>("GET", path, undefined, options),
  post: <T>(path: string, body?: unknown, options?: RequestOptions) => request<T>("POST", path, body, options),
  put: <T>(path: string, body?: unknown, options?: RequestOptions) => request<T>("PUT", path, body, options),
  patch: <T>(path: string, body?: unknown, options?: RequestOptions) => request<T>("PATCH", path, body, options),
  delete: <T>(path: string, options?: RequestOptions) => request<T>("DELETE", path, undefined, options),
  /** Tải file; tên file do backend đặt. */
  download,
};

async function request<T>(method: Method, path: string, body: unknown, options?: RequestOptions): Promise<T> {
  const response = await exchange(method, path, body, options);
  // 202 (đã nhận, xử lý sau) và 204 không có nội dung
  if (response.status === 202 || response.status === 204) return undefined as T;
  try {
    return (await response.json()) as T;
  } catch (cause) {
    if (isAbort(cause)) throw cause;
    throw new ApiError(response.status, "UNEXPECTED_RESPONSE", vi.errors.unexpected);
  }
}

async function download(path: string, options?: RequestOptions): Promise<{ name: string; blob: Blob }> {
  const response = await exchange("GET", path, undefined, options);
  const name = /filename="([^"]+)"/.exec(response.headers.get("Content-Disposition") ?? "")?.[1] ?? "finora";
  try {
    return { name, blob: await response.blob() };
  } catch (cause) {
    if (isAbort(cause)) throw cause;
    // Mất mạng giữa chừng
    throw new ApiError(0, "NETWORK_ERROR", vi.errors.network);
  }
}

/** Gửi request, trả về response thành công hoặc ném `ApiError`. */
async function exchange(method: Method, path: string, body: unknown, options: RequestOptions = {}): Promise<Response> {
  const url = BASE_PATH + path + toQueryString(options.query);
  const isWrite = method !== "GET";
  if (isWrite && !readCsrfToken()) await refreshCsrfToken(options.signal);

  let response = await send(method, url, body, options.signal);
  let error = response.ok ? null : await toApiError(response);

  // CSRF bị từ chối trước khi backend xử lý, nên gửi lại một lần là an toàn
  if (isWrite && error?.code === "CSRF_INVALID") {
    await refreshCsrfToken(options.signal);
    response = await send(method, url, body, options.signal);
    error = response.ok ? null : await toApiError(response);
  }

  if (error) {
    if (error.code === "UNAUTHENTICATED") onUnauthenticated();
    throw error;
  }
  return response;
}

async function send(method: Method, url: string, body: unknown, signal?: AbortSignal): Promise<Response> {
  const headers = new Headers({ Accept: "application/json" });
  if (method !== "GET") {
    const token = readCsrfToken();
    if (token) headers.set(CSRF_HEADER, token);
  }
  // FormData: để trình duyệt tự đặt Content-Type kèm boundary
  const isForm = body instanceof FormData;
  if (body !== undefined && !isForm) headers.set("Content-Type", "application/json");

  try {
    return await fetch(url, {
      method,
      headers,
      body: body === undefined ? undefined : isForm ? body : JSON.stringify(body),
      credentials: "same-origin",
      cache: "no-store",
      signal,
    });
  } catch (cause) {
    if (isAbort(cause)) throw cause;
    throw new ApiError(0, "NETWORK_ERROR", vi.errors.network);
  }
}

async function refreshCsrfToken(signal?: AbortSignal) {
  await send("GET", `${BASE_PATH}/auth/csrf`, undefined, signal);
}

function readCsrfToken(): string | null {
  const prefix = `${CSRF_COOKIE}=`;
  const cookie = document.cookie.split("; ").find((item) => item.startsWith(prefix));
  return cookie ? decodeURIComponent(cookie.slice(prefix.length)) : null;
}

function toQueryString(query: RequestOptions["query"]): string {
  const params = new URLSearchParams();
  for (const [name, value] of Object.entries(query ?? {})) {
    for (const item of Array.isArray(value) ? value : [value]) {
      if (item !== null && item !== undefined) params.append(name, String(item));
    }
  }
  const text = params.toString();
  return text && `?${text}`;
}

type ProblemDetail = { title?: string; detail?: string; code: string; errors?: FieldProblem[]; traceId?: string | null };

function isProblemDetail(value: unknown): value is ProblemDetail {
  return typeof value === "object" && value !== null && "code" in value && typeof value.code === "string";
}

async function toApiError(response: Response): Promise<ApiError> {
  const body: unknown = await response.json().catch(() => null);
  if (!isProblemDetail(body)) {
    // Ví dụ trang lỗi HTML của proxy khi backend không chạy
    return new ApiError(response.status, "UNEXPECTED_RESPONSE", vi.errors.unexpected);
  }
  return new ApiError(
    response.status,
    body.code,
    body.detail || body.title || vi.errors.unexpected,
    body.errors ?? [],
    body.traceId ?? null,
  );
}

function isAbort(cause: unknown): boolean {
  return cause instanceof DOMException && cause.name === "AbortError";
}
