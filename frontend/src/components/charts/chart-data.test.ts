import { expect, it } from "vitest";
import { axisMoney, bucketTick, percentLabel, toSlices } from "./chart-data";

const category = (id: number, total: string, percent: string) => ({ categoryId: id, name: `DM ${id}`, color: "#F97316", icon: "utensils", total, percent });

it("tới 6 danh mục thì giữ nguyên", () => {
  const six = [1, 2, 3, 4, 5, 6].map((id) => category(id, "100.00", "16.67"));
  expect(toSlices(six).map(({ category }) => category?.categoryId)).toEqual([1, 2, 3, 4, 5, 6]);
});

it("nhiều hơn 6 thì gộp phần còn lại, không mất đồng nào", () => {
  const slices = toSlices([1, 2, 3, 4, 5, 6].map((id) => category(id, "1000.00", "15.00")).concat(category(7, "90071992547409.93", "6.66"), category(8, "0.07", "3.34")));
  expect(slices).toHaveLength(7);
  expect(slices[6]).toMatchObject({ name: "2 danh mục còn lại", total: "90071992547410.00", percent: "10.00", color: "var(--chart-muted)" });
  expect(slices[6].category).toBeUndefined();
});

it("nhãn trục và phần trăm theo định dạng người dùng", () => {
  expect(bucketTick("2026-12-21", "DAY", "DD_MM_YYYY")).toBe("21/12");
  expect(bucketTick("2026-12-21", "DAY", "YYYY_MM_DD")).toBe("12-21");
  expect(bucketTick("2026-12-01", "MONTH", "DD_MM_YYYY")).toBe("12/2026");
  expect(percentLabel("35.23", "DOT_GROUPING")).toBe("35,2%");
  expect(percentLabel("100.00", "COMMA_GROUPING")).toBe("100%");
  expect(axisMoney(1_500_000, "DOT_GROUPING")).toBe("1,5\u00a0tr");
});
