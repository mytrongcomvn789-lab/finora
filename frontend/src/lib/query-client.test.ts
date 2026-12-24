import { QueryObserver } from "@tanstack/react-query";
import { expect, it, vi } from "vitest";
import { createQueryClient } from "./query-client";

const KEY = ["transactions"];

/** Lần tải đầu do test tự trả lời; các lần sau trả ngay số liệu mới. */
function slowFirstLoad() {
  let answer: (value: string) => void = () => {};
  const queryFn = vi.fn(({ signal }: { signal: AbortSignal }) => {
    void signal;
    return queryFn.mock.calls.length === 1 ? new Promise<string>((resolve) => { answer = resolve; }) : Promise.resolve("mới");
  });
  return { queryFn, answer: (value: string) => answer(value) };
}

it("lưu xong trong lúc trang đang tải lần đầu thì tải lại, không giữ số liệu đọc trước khi lưu", async () => {
  const client = createQueryClient();
  const { queryFn, answer } = slowFirstLoad();
  const observer = new QueryObserver(client, { queryKey: KEY, queryFn });
  const stop = observer.subscribe(() => {});
  const refreshed = client.invalidateQueries({ queryKey: KEY });
  answer("cũ");
  await refreshed;
  await vi.waitFor(() => expect(observer.getCurrentResult().data).toBe("mới"));
  expect(queryFn).toHaveBeenCalledTimes(2);
  stop();
});

it("chỉ đánh dấu cũ thì không huỷ lần tải đang chạy, nếu không trang sẽ chờ mãi", async () => {
  const client = createQueryClient();
  const { queryFn, answer } = slowFirstLoad();
  const observer = new QueryObserver(client, { queryKey: KEY, queryFn });
  const stop = observer.subscribe(() => {});
  await client.invalidateQueries({ queryKey: KEY, refetchType: "none" });
  answer("cũ");
  await vi.waitFor(() => expect(observer.getCurrentResult().data).toBe("cũ"));
  stop();
});
