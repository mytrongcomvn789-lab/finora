import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, expect, it, vi } from "vitest";
import { settingsApi } from "@/features/settings/api";
import { walletsApi } from "@/features/wallets/api";
import type { Wallet } from "@/features/wallets/types";
import { ApiError } from "@/lib/api-client";
import { AdjustBalanceDialog } from "./adjust-balance-dialog";
import { WalletFormDialog } from "./wallet-form-dialog";

const WALLET: Wallet = {
  id: 7, name: "Vietcombank", type: "BANK", description: null, currency: "VND", initialBalance: "5000000.00", currentBalance: "1250000.00",
  status: "ACTIVE", linkedGoalId: null, isNegative: false, createdAt: "", updatedAt: "", archivedAt: null, version: 3,
};
const client = new QueryClient();
const wrap = (dialog: React.ReactNode) => <QueryClientProvider client={client}>{dialog}</QueryClientProvider>;
const type = (label: string, value: string) => fireEvent.change(screen.getByLabelText(label), { target: { value } });
const save = () => fireEvent.click(screen.getByRole("button", { name: "Lưu" }));

beforeEach(() => void vi.spyOn(settingsApi, "get").mockReturnValue(new Promise(() => {})));

it("tạo ví: bỏ trống số dư đầu kỳ là 0", async () => {
  const create = vi.spyOn(walletsApi, "create").mockResolvedValue(WALLET);
  const onClose = vi.fn();
  render(wrap(<WalletFormDialog onClose={onClose} />));
  save();
  expect(await screen.findByText("Vui lòng nhập tên ví")).toBeInTheDocument();
  type("Tên ví", " Tiền mặt ");
  save();
  await waitFor(() => expect(onClose).toHaveBeenCalledOnce());
  expect(create.mock.calls.map(([body]) => body)).toEqual([{ name: "Tiền mặt", type: "CASH", description: "", initialBalance: "0" }]);
});

it("ví tiết kiệm không nhận số dư đầu kỳ âm", async () => {
  const create = vi.spyOn(walletsApi, "create");
  render(wrap(<WalletFormDialog onClose={() => {}} />));
  type("Tên ví", "Quỹ");
  type("Loại ví", "SAVINGS");
  type("Số dư đầu kỳ", "-5000");
  save();
  expect(await screen.findByText("Ví tiết kiệm không được âm")).toBeInTheDocument();
  expect(create).not.toHaveBeenCalled();
});

it("sửa ví: gửi phiên bản lúc mở form dù ví vừa được tải lại", async () => {
  const update = vi.spyOn(walletsApi, "update").mockResolvedValue(WALLET);
  const { rerender } = render(wrap(<WalletFormDialog wallet={WALLET} onClose={() => {}} />));
  expect(screen.getByLabelText("Số dư đầu kỳ")).toHaveValue("5.000.000");
  rerender(wrap(<WalletFormDialog wallet={{ ...WALLET, name: "Tên mới", version: 4 }} onClose={() => {}} />));
  save();
  await waitFor(() => expect(update).toHaveBeenCalledWith(7, { name: "Vietcombank", type: "BANK", description: "", initialBalance: "5000000", version: 3 }));
});

it("điều chỉnh: xem trước chênh lệch, gửi lại dùng cùng một mã", async () => {
  const adjust = vi.spyOn(walletsApi, "adjust").mockRejectedValue(new ApiError(0, "NETWORK_ERROR", "Mất mạng"));
  render(wrap(<AdjustBalanceDialog wallet={WALLET} onClose={() => {}} />));
  type("Số dư thực tế", "1.250.000");
  expect(screen.getByText("Bằng số dư hiện tại, không cần điều chỉnh")).toBeInTheDocument();
  type("Số dư thực tế", "1.000.000");
  expect(screen.getByText(/−250\.000/)).toBeInTheDocument();
  save();
  expect(await screen.findByRole("alert")).toHaveTextContent("Mất mạng");
  save();
  await waitFor(() => expect(adjust).toHaveBeenCalledTimes(2));
  const [first, second] = adjust.mock.calls.map(([, body]) => body);
  expect(first.actualBalance).toBe("1000000");
  expect(second.clientRequestId).toBe(first.clientRequestId);
});
