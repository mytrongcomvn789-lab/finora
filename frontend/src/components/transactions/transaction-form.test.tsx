import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, expect, it, vi } from "vitest";
import { goalsApi } from "@/features/goals/api";
import type { Goal } from "@/features/goals/types";
import type { Category } from "@/features/categories/types";
import { settingsApi } from "@/features/settings/api";
import { transactionsApi } from "@/features/transactions/api";
import type { Transaction } from "@/features/transactions/types";
import type { Wallet } from "@/features/wallets/types";
import { ApiError } from "@/lib/api-client";
import { todayInVietnam } from "@/lib/date";
import { TransactionForm } from "./transaction-form";

const wallet = (id: number, name: string, extra: Partial<Wallet> = {}) => ({ id, name, type: "CASH", status: "ACTIVE", currentBalance: "100000.00", ...extra }) as Wallet;
const category = (id: number, name: string, type: Category["type"], status: Category["status"] = "ACTIVE") => ({ id, name, type, status, icon: "gift", color: "#F97316" }) as Category;
const WALLETS = [wallet(1, "Tiền mặt"), wallet(2, "Ngân hàng"), wallet(3, "Ví cũ", { status: "ARCHIVED" }), wallet(4, "Quỹ", { type: "SAVINGS" })];
const CATEGORIES = [category(10, "Ăn uống", "EXPENSE"), category(11, "Lương", "INCOME"), category(12, "Bỏ", "EXPENSE", "ARCHIVED")];
const SAVED = {
  id: 5, type: "EXPENSE", wallet: { id: 3, name: "Ví cũ", type: "CASH" }, toWallet: null, category: { id: 12, name: "Bỏ" }, amount: "30000.00",
  title: null, displayTitle: "Bỏ", note: null, transactionDate: "2026-12-01", isOpeningBalance: false, version: 4,
} as Transaction;

const onDone = vi.fn();
const show = (props: Partial<React.ComponentProps<typeof TransactionForm>> = {}) =>
  render(<QueryClientProvider client={new QueryClient()}><TransactionForm wallets={WALLETS} categories={CATEGORIES} defaultWalletId={1} onDone={onDone} {...props} /></QueryClientProvider>);
const type = (label: string, value: string) => fireEvent.change(screen.getByLabelText(label), { target: { value } });
const pick = (name: string) => fireEvent.click(screen.getByRole("radio", { name }));
const save = () => fireEvent.click(screen.getByRole("button", { name: "Lưu" }));

beforeEach(() => {
  onDone.mockReset();
  vi.spyOn(settingsApi, "get").mockReturnValue(new Promise(() => {}));
});

it("báo lỗi đúng ô khi thiếu, không gọi API", async () => {
  const create = vi.spyOn(transactionsApi, "create");
  show({ defaultWalletId: null });
  save();
  for (const message of ["Vui lòng nhập số tiền", "Vui lòng chọn ví", "Vui lòng chọn danh mục"]) expect(await screen.findByText(message)).toBeInTheDocument();
  expect(create).not.toHaveBeenCalled();
});

it("đổi loại thì danh mục và ô ví nhận đổi theo, danh mục đã chọn bị bỏ", async () => {
  const create = vi.spyOn(transactionsApi, "create").mockResolvedValue(SAVED);
  show();
  expect(screen.queryByRole("radio", { name: /Bỏ/ })).not.toBeInTheDocument();
  type("Số tiền", "50000");
  pick("Ăn uống");
  pick("Thu");
  expect(screen.queryByRole("radio", { name: "Ăn uống" })).not.toBeInTheDocument();
  expect(screen.getByRole("radio", { name: "Lương" })).not.toBeChecked();

  pick("Chuyển tiền");
  expect(screen.queryByRole("radio", { name: "Lương" })).not.toBeInTheDocument();
  type("Đến ví", "1");
  save();
  expect(await screen.findByText("Ví nhận phải khác ví chuyển")).toBeInTheDocument();
  type("Đến ví", "2");
  save();
  await waitFor(() => expect(onDone).toHaveBeenCalledOnce());
  expect(create.mock.calls[0][0]).toEqual({
    type: "TRANSFER", walletId: 1, toWalletId: 2, categoryId: null, amount: "50000", title: "", note: "",
    transactionDate: todayInVietnam(), clientRequestId: expect.stringMatching(/^[0-9a-f-]{36}$/),
  });
});

it("cảnh báo khi số dư sẽ âm nhưng vẫn cho lưu", () => {
  show();
  type("Số tiền", "150000");
  const preview = within(screen.getByRole("region", { name: "Số dư sau khi lưu" }));
  expect(preview.getByText(/−50\.000/)).toBeInTheDocument();
  expect(preview.getByText("Số dư ví sẽ âm")).toBeInTheDocument();
  expect(screen.getByRole("button", { name: "Lưu" })).toBeEnabled();
});

it("gửi lại sau lỗi mạng dùng cùng một mã, lỗi của ô hiện dưới ô đó", async () => {
  const create = vi.spyOn(transactionsApi, "create")
    .mockRejectedValueOnce(new ApiError(0, "NETWORK_ERROR", "Mất mạng"))
    .mockRejectedValueOnce(new ApiError(422, "WALLET_ARCHIVED", "Ví đã lưu trữ", [{ field: "walletId", code: "WALLET_ARCHIVED", message: "Ví này vừa lưu trữ" }]));
  show();
  type("Số tiền", "1000");
  pick("Ăn uống");
  save();
  expect(await screen.findByRole("alert")).toHaveTextContent("Mất mạng");
  save();
  await waitFor(() => expect(screen.getByLabelText("Ví")).toHaveAccessibleDescription("Ví này vừa lưu trữ"));
  expect(create.mock.calls[1][0].clientRequestId).toBe(create.mock.calls[0][0].clientRequestId);
  expect(onDone).not.toHaveBeenCalled();
});

it("sửa: giữ được ví và danh mục đã lưu trữ, gửi kèm phiên bản", async () => {
  const update = vi.spyOn(transactionsApi, "update").mockResolvedValue(SAVED);
  show({ transaction: SAVED });
  expect(screen.getByLabelText("Ví")).toHaveValue("3");
  expect(screen.getByRole("radio", { name: "Bỏ (đã lưu trữ)" })).toBeChecked();
  type("Số tiền", "45000");
  save();
  await waitFor(() => expect(update).toHaveBeenCalledWith(5, {
    type: "EXPENSE", walletId: 3, toWalletId: null, categoryId: 12, amount: "45000", title: "", note: "", transactionDate: "2026-12-01", version: 4,
  }));
});

it("sửa điều chỉnh số dư: form rút gọn, nhận số âm", async () => {
  const update = vi.spyOn(transactionsApi, "update").mockResolvedValue(SAVED);
  show({ transaction: { ...SAVED, type: "ADJUSTMENT", category: null, amount: "-20000.00" } });
  expect(screen.queryByLabelText("Ví")).not.toBeInTheDocument();
  expect(screen.getByLabelText("Số tiền")).toHaveValue("−20.000");
  save();
  await waitFor(() => expect(update.mock.calls[0]?.[1]).toMatchObject({ type: "ADJUSTMENT", amount: "-20000", walletId: 3, categoryId: null }));
});

it("chuyển tiền vào hoặc ra ví của mục tiêu thì nói trước là góp hoặc rút", async () => {
  vi.spyOn(goalsApi, "list").mockResolvedValue([{ id: 9, name: "Du lịch" } as Goal]);
  show({ wallets: [wallet(1, "Tiền mặt"), wallet(4, "Quỹ", { type: "SAVINGS", linkedGoalId: 9 })] });
  expect(goalsApi.list).not.toHaveBeenCalled();
  pick("Chuyển tiền");
  type("Đến ví", "4");
  expect(await screen.findByText("Sẽ ghi nhận là góp cho mục tiêu “Du lịch”.")).toBeInTheDocument();
  type("Từ ví", "4");
  type("Đến ví", "1");
  expect(await screen.findByText("Sẽ ghi nhận là rút từ mục tiêu “Du lịch”.")).toBeInTheDocument();
  pick("Chi");
  expect(screen.queryByText(/Sẽ ghi nhận/)).toBeNull();
});
