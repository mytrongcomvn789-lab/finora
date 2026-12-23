import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, expect, it, vi } from "vitest";
import { budgetsApi } from "@/features/budgets/api";
import { suggestedStart } from "@/features/budgets/period";
import type { Budget } from "@/features/budgets/types";
import { categoriesApi } from "@/features/categories/api";
import type { Category } from "@/features/categories/types";
import { settingsApi } from "@/features/settings/api";
import { ApiError } from "@/lib/api-client";
import { BudgetFormDialog } from "./budget-form-dialog";

const category = (id: number, name: string, extra: Partial<Category> = {}): Category => ({
  id, name, type: "EXPENSE", icon: "utensils", color: "#ef4444", description: null, isDefault: true, isSystem: false, status: "ACTIVE", createdAt: "", updatedAt: "", ...extra,
});
const BUDGET: Budget = {
  id: 9, name: "Đi lại", category: { id: 3, name: "Taxi", icon: "car", color: "#3b82f6", status: "ARCHIVED" }, amount: "500000.00", period: "WEEKLY",
  startDate: "2026-11-02", endDate: "2026-12-31", isActive: true, currentPeriod: null, createdAt: "", updatedAt: "", version: 4,
};
const wrap = (dialog: React.ReactNode) => <QueryClientProvider client={new QueryClient()}>{dialog}</QueryClientProvider>;
const type = (label: string, value: string) => fireEvent.change(screen.getByLabelText(label), { target: { value } });
const save = () => fireEvent.click(screen.getByRole("button", { name: "Lưu" }));

beforeEach(() => {
  vi.spyOn(settingsApi, "get").mockReturnValue(new Promise(() => {}));
  vi.spyOn(categoriesApi, "list").mockResolvedValue([
    category(1, "Ăn uống"), category(2, "Mua sắm"), category(3, "Taxi", { status: "ARCHIVED" }), category(4, "Lương", { type: "INCOME" }),
  ]);
});

it("tạo mới: chỉ chọn được danh mục chi đang dùng, điền sẵn tên và đầu kỳ", async () => {
  const create = vi.spyOn(budgetsApi, "create").mockResolvedValue(BUDGET);
  const onClose = vi.fn();
  render(wrap(<BudgetFormDialog onClose={onClose} />));
  await screen.findByRole("option", { name: "Ăn uống" });
  expect(screen.queryByRole("option", { name: /Taxi|Lương/ })).toBeNull();
  save();
  expect(await screen.findByText("Vui lòng chọn danh mục hoặc tổng chi tiêu")).toBeInTheDocument();
  expect(screen.getByText("Vui lòng nhập số tiền")).toBeInTheDocument();

  type("Áp dụng cho", "1");
  expect(screen.getByLabelText("Tên ngân sách")).toHaveValue("Ăn uống");
  type("Áp dụng cho", "ALL");
  expect(screen.getByLabelText("Tên ngân sách")).toHaveValue("Tổng chi tiêu");
  type("Tên ngân sách", "Chi cả năm");
  type("Áp dụng cho", "2");
  type("Áp dụng cho", "ALL");
  type("Mức chi tối đa", "60.000.000");
  type("Kỳ", "YEARLY");
  save();
  await waitFor(() => expect(onClose).toHaveBeenCalledOnce());
  expect(create.mock.calls[0][0]).toEqual({
    name: "Chi cả năm", categoryId: null, amount: "60000000", period: "YEARLY", startDate: suggestedStart("YEARLY"), endDate: null,
  });
});

it("khoảng tự chọn cần ngày kết thúc; số tiền phải lớn hơn 0", async () => {
  const create = vi.spyOn(budgetsApi, "create");
  render(wrap(<BudgetFormDialog onClose={() => {}} />));
  await screen.findByRole("option", { name: "Ăn uống" });
  type("Áp dụng cho", "1");
  type("Mức chi tối đa", "0");
  type("Kỳ", "CUSTOM");
  save();
  expect(await screen.findByText("Vui lòng chọn ngày kết thúc")).toBeInTheDocument();
  expect(screen.getByText("Số tiền phải lớn hơn 0")).toBeInTheDocument();
  expect(create).not.toHaveBeenCalled();
});

it("sửa: giữ danh mục đã lưu trữ, bỏ được ngày kết thúc, báo trùng ngay dưới ô danh mục", async () => {
  const update = vi.spyOn(budgetsApi, "update").mockRejectedValue(new ApiError(409, "BUDGET_DUPLICATE", "Danh mục này đã có ngân sách"));
  render(wrap(<BudgetFormDialog budget={BUDGET} onClose={() => {}} />));
  expect(screen.getByLabelText("Áp dụng cho")).toHaveValue("3");
  await screen.findByRole("option", { name: "Ăn uống" });
  expect(screen.getByLabelText("Áp dụng cho")).toHaveValue("3");
  fireEvent.click(screen.getByRole("button", { name: "Bỏ ngày kết thúc" }));
  type("Kỳ", "MONTHLY");
  save();
  await waitFor(() => expect(screen.getByLabelText("Áp dụng cho")).toHaveAccessibleDescription("Danh mục này đã có ngân sách"));
  expect(update).toHaveBeenCalledWith(9, {
    name: "Đi lại", categoryId: 3, amount: "500000", period: "MONTHLY", startDate: "2026-11-02", endDate: null, version: 4,
  });
});
