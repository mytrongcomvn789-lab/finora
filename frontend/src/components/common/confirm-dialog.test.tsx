import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { expect, it, vi } from "vitest";
import { ApiError } from "@/lib/api-client";
import { ConfirmDialog } from "./confirm-dialog";

const blocked = new ApiError(409, "WALLET_HAS_TRANSACTIONS", "Bạn có thể lưu trữ ví");
const refusal = { codes: ["WALLET_HAS_TRANSACTIONS"], reason: "Ví đã có giao dịch" };
const props = { title: "Xoá ví?", description: "Không hoàn tác được." };

it("xoá xong thì đóng", async () => {
  const onClose = vi.fn();
  render(<ConfirmDialog {...props} onConfirm={async () => {}} onClose={onClose} />);
  fireEvent.click(screen.getByRole("button", { name: "Xoá" }));
  await waitFor(() => expect(onClose).toHaveBeenCalledOnce());
});

it("bị chặn thì giải thích và đề xuất lưu trữ", async () => {
  const onClose = vi.fn();
  const archive = vi.fn().mockResolvedValue(undefined);
  render(
    <ConfirmDialog
      {...props}
      onConfirm={() => Promise.reject(blocked)}
      blocked={{ ...refusal, alternative: { hint: "Lưu trữ vẫn giữ giao dịch.", label: "Lưu trữ", onSelect: archive } }}
      onClose={onClose}
    />,
  );
  fireEvent.click(screen.getByRole("button", { name: "Xoá" }));
  expect(await screen.findByRole("alert")).toHaveTextContent("Ví đã có giao dịch");
  expect(screen.queryByRole("button", { name: "Xoá" })).not.toBeInTheDocument();
  expect(onClose).not.toHaveBeenCalled();
  fireEvent.click(screen.getByRole("button", { name: "Lưu trữ" }));
  await waitFor(() => expect(onClose).toHaveBeenCalledOnce());
  expect(archive).toHaveBeenCalledOnce();
});

it("lỗi khác thì vẫn cho thử xoá lại", async () => {
  render(<ConfirmDialog {...props} onConfirm={() => Promise.reject(new ApiError(0, "NETWORK_ERROR", "Mất mạng"))} onClose={() => {}} />);
  fireEvent.click(screen.getByRole("button", { name: "Xoá" }));
  expect(await screen.findByRole("alert")).toHaveTextContent("Mất mạng");
  expect(screen.getByRole("button", { name: "Xoá" })).toBeEnabled();
});

it("bị chặn mà không có việc làm thay thì chỉ nêu lý do", async () => {
  render(<ConfirmDialog {...props} onConfirm={() => Promise.reject(blocked)} blocked={refusal} onClose={() => {}} />);
  fireEvent.click(screen.getByRole("button", { name: "Xoá" }));
  expect(await screen.findByRole("alert")).toHaveTextContent("Ví đã có giao dịch");
  expect(screen.getAllByRole("button").map((button) => button.getAttribute("aria-label") ?? button.textContent)).toEqual(["Đóng", "Đóng"]);
});
