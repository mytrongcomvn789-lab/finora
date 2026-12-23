import { expect, it } from "vitest";
import { statusOf, suggestedStart } from "./period";
import type { Budget } from "./types";

it("ngày bắt đầu gợi ý là đầu kỳ hiện tại, tuần bắt đầu thứ Hai", () => {
  const starts = (["WEEKLY", "MONTHLY", "YEARLY", "CUSTOM"] as const).map((period) => suggestedStart(period, "2026-12-23"));
  expect(starts).toEqual(["2026-12-21", "2026-12-01", "2026-01-01", "2026-12-23"]);
});

it("phân biệt ngân sách đang áp dụng, chưa bắt đầu và đã kết thúc", () => {
  const budget = { currentPeriod: null, startDate: "2026-12-24" } as Budget;
  expect(statusOf(budget, "2026-12-23")).toBe("UPCOMING");
  expect(statusOf(budget, "2026-12-24")).toBe("ENDED");
  expect(statusOf({ ...budget, currentPeriod: {} as Budget["currentPeriod"] }, "2026-12-23")).toBe("CURRENT");
});
