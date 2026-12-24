import { beforeEach, describe, expect, it, vi } from "vitest";
import { api, ApiError, setUnauthenticatedHandler } from "./api-client";

const fetchMock = vi.fn<typeof fetch>();
const onUnauthenticated = vi.fn();

const json = (status: number, body: unknown) => new Response(JSON.stringify(body), { status });
const noContent = () => new Response(null, { status: 204 });
const problem = (status: number, code: string, extra = {}) => json(status, { code, title: "Tiêu đề", detail: "Chi tiết", ...extra });
const setCsrf = (token: string) => (document.cookie = `XSRF-TOKEN=${token}; path=/`);
const call = (index: number) => {
  const [url, init] = fetchMock.mock.calls[index];
  return { url, method: init?.method, body: init?.body, headers: new Headers(init?.headers) };
};
const failure = async (promise: Promise<unknown>) => {
  const error = await promise.then(() => null, (cause: unknown) => cause);
  expect(error).toBeInstanceOf(ApiError);
  return error as ApiError;
};

beforeEach(() => {
  fetchMock.mockReset();
  onUnauthenticated.mockReset();
  vi.stubGlobal("fetch", fetchMock);
  setUnauthenticatedHandler(onUnauthenticated);
  document.cookie = "XSRF-TOKEN=; path=/; max-age=0";
});

describe("api-client", () => {
  it("GET gửi query lặp tên, bỏ giá trị trống, không gửi CSRF", async () => {
    setCsrf("t1");
    fetchMock.mockResolvedValueOnce(json(200, { ok: true }));
    await expect(api.get("/transactions", { query: { type: ["INCOME", "EXPENSE"], page: 0, q: undefined, w: null } })).resolves.toEqual({ ok: true });
    expect(call(0).url).toBe("/api/v1/transactions?type=INCOME&type=EXPENSE&page=0");
    expect(call(0).headers.has("X-XSRF-TOKEN")).toBe(false);
  });

  it("POST gửi JSON kèm CSRF từ cookie", async () => {
    setCsrf("a%2Bb");
    fetchMock.mockResolvedValueOnce(json(201, { id: 1 }));
    await api.post("/wallets", { name: "Ví" });
    expect(call(0).headers.get("X-XSRF-TOKEN")).toBe("a+b");
    expect(call(0).headers.get("Content-Type")).toBe("application/json");
    expect(call(0).body).toBe('{"name":"Ví"}');
  });

  it("chưa có cookie CSRF thì lấy trước khi ghi", async () => {
    fetchMock.mockImplementationOnce(async () => (setCsrf("moi"), noContent())).mockResolvedValueOnce(noContent());
    await expect(api.delete("/wallets/1")).resolves.toBeUndefined();
    expect(call(0).url).toBe("/api/v1/auth/csrf");
    expect(call(1).headers.get("X-XSRF-TOKEN")).toBe("moi");
  });

  it("CSRF cũ: lấy mã mới và gửi lại đúng một lần", async () => {
    setCsrf("cu");
    fetchMock
      .mockResolvedValueOnce(problem(403, "CSRF_INVALID"))
      .mockImplementationOnce(async () => (setCsrf("moi"), noContent()))
      .mockResolvedValueOnce(problem(403, "CSRF_INVALID"));
    expect((await failure(api.post("/wallets", {}))).code).toBe("CSRF_INVALID");
    expect(fetchMock).toHaveBeenCalledTimes(3);
    expect(call(2).headers.get("X-XSRF-TOKEN")).toBe("moi");
  });

  it("không gửi lại khi gặp lỗi khác", async () => {
    setCsrf("t");
    fetchMock.mockResolvedValueOnce(problem(500, "INTERNAL_ERROR"));
    await failure(api.post("/transactions", {}));
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it("chuyển ProblemDetail thành ApiError", async () => {
    const errors = [{ field: "amount", code: "INVALID_MONEY", message: "Số tiền không hợp lệ" }];
    fetchMock.mockResolvedValueOnce(problem(400, "VALIDATION_FAILED", { errors, traceId: "abc" }));
    expect(await failure(api.get("/x"))).toMatchObject({ status: 400, code: "VALIDATION_FAILED", message: "Chi tiết", errors, traceId: "abc" });
  });

  it("chỉ hết phiên mới chuyển về đăng nhập, sai mật khẩu thì không", async () => {
    setCsrf("t");
    fetchMock.mockResolvedValueOnce(problem(401, "INVALID_CREDENTIALS"));
    await failure(api.post("/auth/login", {}));
    expect(onUnauthenticated).not.toHaveBeenCalled();
    fetchMock.mockResolvedValueOnce(problem(401, "UNAUTHENTICATED"));
    await failure(api.get("/wallets"));
    expect(onUnauthenticated).toHaveBeenCalledOnce();
  });

  it("mất mạng và phản hồi không phải JSON", async () => {
    fetchMock.mockRejectedValueOnce(new TypeError("Failed to fetch"));
    expect(await failure(api.get("/x"))).toMatchObject({ status: 0, code: "NETWORK_ERROR" });
    fetchMock.mockResolvedValueOnce(new Response("<html>", { status: 502 }));
    expect(await failure(api.get("/x"))).toMatchObject({ status: 502, code: "UNEXPECTED_RESPONSE" });
    fetchMock.mockResolvedValueOnce(new Response("<html>", { status: 200 }));
    expect(await failure(api.get("/x"))).toMatchObject({ code: "UNEXPECTED_RESPONSE" });
  });

  it("huỷ request không bị coi là mất mạng", async () => {
    fetchMock.mockRejectedValueOnce(new DOMException("aborted", "AbortError"));
    await expect(api.get("/x")).rejects.toMatchObject({ name: "AbortError" });
  });

  it("upload FormData không tự đặt Content-Type", async () => {
    setCsrf("t");
    fetchMock.mockResolvedValueOnce(json(200, {}));
    await api.post("/users/me/avatar", new FormData());
    expect(call(0).headers.has("Content-Type")).toBe(false);
  });
});

it("202 không có nội dung là thành công", async () => {
  setCsrf("abc");
  fetchMock.mockResolvedValueOnce(new Response("", { status: 202 }));
  await expect(api.post("/auth/forgot-password", {})).resolves.toBeUndefined();
});

it("tải file kèm tên do backend đặt; lỗi thì ném ApiError như request thường", async () => {
  const headers = { "Content-Disposition": 'attachment; filename="bao-cao.xlsx"' };
  fetchMock.mockResolvedValueOnce(new Response("abc", { status: 200, headers }));
  const file = await api.download("/reports/export", { query: { format: "XLSX" } });
  expect(call(0).url).toBe("/api/v1/reports/export?format=XLSX");
  expect(file.name).toBe("bao-cao.xlsx");
  expect(file.blob.size).toBe(3);

  fetchMock.mockResolvedValueOnce(problem(422, "REPORT_RANGE_TOO_LARGE"));
  expect((await failure(api.download("/reports/export"))).code).toBe("REPORT_RANGE_TOO_LARGE");
});
