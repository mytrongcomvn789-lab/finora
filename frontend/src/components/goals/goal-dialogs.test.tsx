import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, expect, it, vi } from "vitest";
import { goalsApi } from "@/features/goals/api";
import type { ContributionResult, Goal } from "@/features/goals/types";
import { settingsApi } from "@/features/settings/api";
import { walletsApi } from "@/features/wallets/api";
import type { Wallet, WalletList } from "@/features/wallets/types";
import { ApiError } from "@/lib/api-client";
import { todayInVietnam } from "@/lib/date";
import { ContributionDialog } from "./contribution-dialog";
import { GoalFormDialog } from "./goal-form-dialog";
import { GoalProgress } from "./goal-progress";

const wallet = (id: number, name: string, extra: Partial<Wallet> = {}) =>
  ({ id, name, type: "CASH", status: "ACTIVE", currentBalance: "100000.00", linkedGoalId: null, ...extra }) as Wallet;
const WALLETS = [
  wallet(1, "Tiền mặt"), wallet(2, "Ngân hàng"), wallet(3, "Ví cũ", { status: "ARCHIVED" }),
  wallet(4, "Quỹ du lịch", { type: "SAVINGS", linkedGoalId: 9 }), wallet(5, "Sổ trống", { type: "SAVINGS" }), wallet(6, "Sổ cũ", { type: "SAVINGS", status: "ARCHIVED" }),
];
const GOAL: Goal = {
  id: 9, name: "Du lịch", description: null, targetAmount: "5000000.00", currentAmount: "300000.00", remainingAmount: "4700000.00", progressPercent: "6.00",
  wallet: { id: 4, name: "Quỹ du lịch", status: "ACTIVE" }, startDate: "2026-12-01", targetDate: "2027-06-01", status: "IN_PROGRESS",
  completedAt: null, createdAt: "", updatedAt: "", version: 3,
};
const show = (node: React.ReactNode) => render(<QueryClientProvider client={new QueryClient()}>{node}</QueryClientProvider>);
const type = (label: string, value: string) => fireEvent.change(screen.getByLabelText(label), { target: { value } });
const save = () => fireEvent.click(screen.getByRole("button", { name: "Lưu" }));

beforeEach(() => {
  vi.spyOn(settingsApi, "get").mockReturnValue(new Promise(() => {}));
  vi.spyOn(walletsApi, "list").mockResolvedValue({ items: WALLETS } as WalletList);
});

it("tạo mục tiêu: báo ô thiếu, chỉ cho chọn ví tiết kiệm còn trống", async () => {
  const create = vi.spyOn(goalsApi, "create").mockResolvedValue(GOAL);
  const onClose = vi.fn();
  show(<GoalFormDialog onClose={onClose} />);
  await screen.findByRole("option", { name: /Sổ trống/ });
  expect(screen.queryByRole("option", { name: /Tiền mặt|Quỹ du lịch|Sổ cũ/ })).toBeNull();
  save();
  expect(await screen.findByText("Vui lòng nhập tên mục tiêu")).toBeInTheDocument();
  expect(screen.getByText("Vui lòng nhập số tiền")).toBeInTheDocument();
  expect(create).not.toHaveBeenCalled();

  type("Tên mục tiêu", "Laptop");
  type("Số tiền mục tiêu", "20.000.000");
  save();
  await waitFor(() => expect(onClose).toHaveBeenCalledOnce());
  expect(create.mock.calls[0][0]).toEqual({
    name: "Laptop", targetAmount: "20000000", startDate: todayInVietnam(), targetDate: null, walletId: null, description: "",
  });
});

it("sửa mục tiêu: không đổi được ví, bỏ được ngày mục tiêu, gửi kèm phiên bản", async () => {
  const update = vi.spyOn(goalsApi, "update").mockResolvedValue(GOAL);
  show(<GoalFormDialog goal={GOAL} onClose={() => {}} />);
  expect(screen.queryByLabelText("Ví tiết kiệm")).toBeNull();
  fireEvent.click(screen.getByRole("button", { name: "Bỏ ngày mục tiêu" }));
  save();
  await waitFor(() => expect(update).toHaveBeenCalledOnce());
  expect(update.mock.calls[0]).toEqual([9, { name: "Du lịch", targetAmount: "5000000", startDate: "2026-12-01", targetDate: null, description: "", version: 3 }]);
});

it("góp tiền: chọn sẵn ví mặc định, gửi lại sau lỗi vẫn dùng cùng một mã", async () => {
  const deposit = vi.spyOn(goalsApi, "deposit")
    .mockRejectedValueOnce(new ApiError(409, "WALLET_ARCHIVED", "Ví đã được lưu trữ"))
    .mockResolvedValue({ goal: { ...GOAL, status: "COMPLETED" } } as ContributionResult);
  const onClose = vi.fn();
  show(<ContributionDialog goal={GOAL} direction="DEPOSIT" wallets={WALLETS} defaultWalletId={2} onClose={onClose} />);
  expect(screen.getByLabelText("Từ ví")).toHaveValue("2");
  expect(screen.queryByRole("option", { name: /Quỹ du lịch|Ví cũ/ })).toBeNull();
  type("Số tiền", "200000");
  expect(screen.getByText(/^500\.000/)).toBeInTheDocument();
  save();
  await waitFor(() => expect(screen.getByLabelText("Từ ví")).toHaveAccessibleDescription("Ví đã được lưu trữ"));
  type("Từ ví", "1");
  save();
  await waitFor(() => expect(onClose).toHaveBeenCalledOnce());
  const [first, second] = deposit.mock.calls.map(([, body]) => body);
  expect(second).toEqual({ clientRequestId: first.clientRequestId, walletId: 1, amount: "200000", contributionDate: todayInVietnam(), note: "" });
});

it("rút tiền: không quá số đang có, rút hết thì được", async () => {
  const withdraw = vi.spyOn(goalsApi, "withdraw").mockResolvedValue({ goal: GOAL } as ContributionResult);
  show(<ContributionDialog goal={GOAL} direction="WITHDRAWAL" wallets={WALLETS} onClose={() => {}} />);
  type("Đến ví", "1");
  type("Số tiền", "300001");
  save();
  expect(await screen.findByText("Không rút được nhiều hơn số đang có")).toBeInTheDocument();
  expect(withdraw).not.toHaveBeenCalled();
  type("Số tiền", "300000");
  save();
  await waitFor(() => expect(withdraw).toHaveBeenCalledOnce());
});

it("gần đủ tiền thì không làm tròn thành 100%", () => {
  show(<GoalProgress goal={{ ...GOAL, progressPercent: "99.99", remainingAmount: "500.00" }} />);
  expect(screen.getByRole("progressbar", { name: "Tiến độ mục tiêu Du lịch" })).toHaveAttribute("aria-valuetext", "Đã đạt 99,9%");
  expect(screen.getByText("Đã đạt 99,9%")).toBeInTheDocument();
});
