import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, expect, it, vi } from "vitest";
import { categoriesApi } from "@/features/categories/api";
import type { Category } from "@/features/categories/types";
import { recurringApi } from "@/features/recurring/api";
import type { ConfirmedExecution, Execution, RecurringRule } from "@/features/recurring/types";
import { settingsApi } from "@/features/settings/api";
import type { Settings } from "@/features/settings/types";
import { walletsApi } from "@/features/wallets/api";
import type { Wallet, WalletList } from "@/features/wallets/types";
import { ApiError } from "@/lib/api-client";
import { addDays, todayInVietnam } from "@/lib/date";
import { PendingExecutions } from "./pending-executions";
import { RecurringFormDialog } from "./recurring-form-dialog";
import { RecurringRuleRow } from "./recurring-rule-row";

const TODAY = todayInVietnam();
const wallet = (id: number, name: string, status: Wallet["status"] = "ACTIVE") =>
  ({ id, name, type: "CASH", status, currentBalance: "100000.00", linkedGoalId: null }) as Wallet;
const category = (id: number, name: string, type: Category["type"]) => ({ id, name, type, icon: "utensils", color: "#ef4444", status: "ACTIVE" }) as Category;
const RULE: RecurringRule = {
  id: 7, name: "Tiền điện", type: "EXPENSE", amount: "450000.00", wallet: { id: 1, name: "Tiền mặt", status: "ACTIVE" }, toWallet: null,
  category: category(11, "Hoá đơn", "EXPENSE"), note: null, frequency: "MONTHLY", mode: "CONFIRM", startDate: "2026-01-31", endDate: null,
  nextRunDate: "2099-01-31", status: "ACTIVE", pendingCount: 1, createdAt: "", updatedAt: "", version: 5,
};
const EXECUTION: Execution = {
  id: 70, scheduledDate: TODAY, status: "PENDING_CONFIRMATION", amount: "450000.00", transactionId: null, failureReason: null, expiresOn: addDays(TODAY, 7), processedAt: null,
};
const show = (node: React.ReactNode) =>
  render(<QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>{node}</QueryClientProvider>);
const type = (label: string, value: string) => fireEvent.change(screen.getByLabelText(label), { target: { value } });
const click = (name: string) => fireEvent.click(screen.getByRole("button", { name, hidden: true }));

beforeEach(() => {
  vi.spyOn(settingsApi, "get").mockResolvedValue({ defaultWalletId: 2, dateFormat: "DD_MM_YYYY", numberFormat: "DOT_GROUPING" } as Settings);
  vi.spyOn(walletsApi, "list").mockResolvedValue({ items: [wallet(1, "Tiền mặt"), wallet(2, "Ngân hàng"), wallet(3, "Ví cũ", "ARCHIVED")] } as WalletList);
  vi.spyOn(categoriesApi, "list").mockResolvedValue([category(11, "Hoá đơn", "EXPENSE"), category(12, "Lương", "INCOME")]);
  vi.spyOn(recurringApi, "executions").mockResolvedValue({ items: [EXECUTION], page: 0, size: 20, totalElements: 1, totalPages: 1 });
});

it("tạo lịch: báo ô thiếu", async () => {
  const create = vi.spyOn(recurringApi, "create").mockResolvedValue(RULE);
  show(<RecurringFormDialog onClose={() => {}} />);
  await screen.findByLabelText("Ví");
  click("Lưu");
  expect(await screen.findByText("Vui lòng nhập tên")).toBeInTheDocument();
  expect(screen.getByText("Vui lòng nhập số tiền")).toBeInTheDocument();
  expect(screen.getByText("Vui lòng chọn danh mục")).toBeInTheDocument();
  expect(create).not.toHaveBeenCalled();
});

it("tạo lịch: chọn sẵn ví mặc định và ngày hôm nay", async () => {
  const create = vi.spyOn(recurringApi, "create").mockResolvedValue(RULE);
  const onClose = vi.fn();
  show(<RecurringFormDialog onClose={onClose} />);
  await waitFor(() => expect(screen.getByLabelText("Ví")).toHaveValue("2"));
  fireEvent.click(screen.getByLabelText("Thu"));
  type("Tên", " Lương ");
  type("Số tiền", "9.000.000");
  fireEvent.click(screen.getByLabelText("Lương"));
  type("Tần suất", "DAILY");
  fireEvent.click(screen.getByLabelText("Chờ xác nhận"));
  click("Lưu");
  await waitFor(() => expect(onClose).toHaveBeenCalledOnce());
  expect(create.mock.calls[0][0]).toEqual({
    name: "Lương", type: "INCOME", amount: "9000000", walletId: 2, toWalletId: null, categoryId: 12, frequency: "DAILY", mode: "CONFIRM",
    startDate: TODAY, endDate: null, note: "",
  });
});

it("sửa lịch: giữ được ngày bắt đầu cũ, đổi sang chuyển tiền thì cần ví nhận khác ví chuyển", async () => {
  const update = vi.spyOn(recurringApi, "update").mockResolvedValue(RULE);
  show(<RecurringFormDialog rule={RULE} onClose={() => {}} />);
  await waitFor(() => expect(screen.getByLabelText("Ví")).toHaveValue("1"));
  expect(screen.getByLabelText("Tần suất")).toHaveAccessibleDescription(/^Ngày 31 hằng tháng\. Tháng không có ngày này/);
  fireEvent.click(screen.getByLabelText("Chuyển tiền"));
  type("Đến ví", "1");
  click("Lưu");
  expect(await screen.findByText("Ví nhận phải khác ví chuyển")).toBeInTheDocument();
  type("Đến ví", "2");
  click("Lưu");
  await waitFor(() => expect(update).toHaveBeenCalledOnce());
  expect(update.mock.calls[0]).toEqual([7, expect.objectContaining({ type: "TRANSFER", walletId: 1, toWalletId: 2, categoryId: null, startDate: "2026-01-31", version: 5 })]);
});

it("chưa có ví đang hoạt động thì dẫn tới trang Ví", async () => {
  vi.spyOn(walletsApi, "list").mockResolvedValue({ items: [wallet(3, "Ví cũ", "ARCHIVED")] } as WalletList);
  show(<RecurringFormDialog onClose={() => {}} />);
  expect(await screen.findByRole("link", { name: "Tới trang Ví" })).toHaveAttribute("href", "/wallets");
});

it("xác nhận kỳ chờ với số tiền đã sửa; bị từ chối thì kỳ vẫn còn đó kèm lý do", async () => {
  const confirm = vi.spyOn(recurringApi, "confirm")
    .mockRejectedValueOnce(new ApiError(422, "WALLET_ARCHIVED", "Ví đã lưu trữ"))
    .mockResolvedValue({} as ConfirmedExecution);
  show(<PendingExecutions rules={[RULE, { ...RULE, id: 8, pendingCount: 0 }]} />);
  const card = within(await screen.findByRole("form", { name: "Tiền điện, Hôm nay" }));
  expect(recurringApi.executions).toHaveBeenCalledTimes(1);
  type("Số tiền chi", "0");
  fireEvent.click(card.getByRole("button", { name: "Xác nhận" }));
  expect(card.getByLabelText("Số tiền chi")).toHaveAccessibleDescription("Số tiền phải lớn hơn 0");
  expect(confirm).not.toHaveBeenCalled();

  type("Số tiền chi", "520000");
  fireEvent.click(card.getByRole("button", { name: "Xác nhận" }));
  expect(await card.findByRole("alert")).toHaveTextContent("Ví đã lưu trữ");
  expect(card.getByLabelText("Số tiền chi")).toHaveValue("520.000");
  await waitFor(() => expect(card.getByRole("button", { name: "Xác nhận" })).toBeEnabled());
  fireEvent.click(card.getByRole("button", { name: "Xác nhận" }));
  await waitFor(() => expect(confirm).toHaveBeenCalledTimes(2));
  expect(confirm).toHaveBeenLastCalledWith(7, 70, "520000");
});

it("menu theo trạng thái: đang chạy, tạm dừng, đã kết thúc", async () => {
  const labels = () => screen.getAllByRole("button", { hidden: true }).map((button) => button.textContent).filter(Boolean);
  const { unmount } = show(<ul><RecurringRuleRow rule={RULE} /></ul>);
  expect(labels()).toEqual(["Bỏ qua kỳ 31/01/2099", "Tạm dừng", "Sửa", "Xoá"]);
  expect(screen.getByText("Kỳ tới: 31/01/2099")).toBeInTheDocument();
  unmount();
  const paused = show(<ul><RecurringRuleRow rule={{ ...RULE, status: "PAUSED" }} /></ul>);
  expect(labels()).toEqual(["Tiếp tục", "Sửa", "Xoá"]);
  expect(screen.queryByText(/Kỳ tới/)).toBeNull();
  paused.unmount();
  show(<ul><RecurringRuleRow rule={{ ...RULE, status: "ENDED", nextRunDate: null }} /></ul>);
  expect(labels()).toEqual(["Sửa", "Xoá"]);
});
