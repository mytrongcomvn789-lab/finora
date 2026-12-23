import { expect, it } from "vitest";
import { describeSchedule, mayFallOnMonthEnd, pendingOf } from "./schedule";
import type { Execution } from "./types";

it("mô tả lịch theo ngày bắt đầu", () => {
  // 15/06/2026 là thứ Hai
  expect(describeSchedule("DAILY", "2026-06-15")).toBe("Hằng ngày");
  expect(describeSchedule("WEEKLY", "2026-06-15")).toBe("Thứ Hai hằng tuần");
  expect(describeSchedule("WEEKLY", "2026-06-21")).toBe("Chủ nhật hằng tuần");
  expect(describeSchedule("MONTHLY", "2026-06-05")).toBe("Ngày 5 hằng tháng");
  expect(describeSchedule("YEARLY", "2026-06-05")).toBe("Ngày 5 tháng 6 hằng năm");
});

it("chỉ báo cuối tháng khi có tháng không có ngày đó", () => {
  expect(mayFallOnMonthEnd("MONTHLY", "2026-06-28")).toBe(false);
  expect(mayFallOnMonthEnd("MONTHLY", "2026-06-29")).toBe(true);
  expect(mayFallOnMonthEnd("YEARLY", "2028-02-29")).toBe(true);
  expect(mayFallOnMonthEnd("YEARLY", "2026-12-31")).toBe(false);
  expect(mayFallOnMonthEnd("WEEKLY", "2026-12-31")).toBe(false);
});

it("kỳ chờ: bỏ kỳ đã xong hoặc đã tới hạn, sắp hết hạn đứng trước", () => {
  const of = (id: number, expiresOn: string | null, status: Execution["status"] = "PENDING_CONFIRMATION") =>
    ({ execution: { id, scheduledDate: "2026-06-15", status, expiresOn } as Execution });
  const found = pendingOf([of(1, "2026-06-22"), of(2, "2026-06-17"), of(3, "2026-06-16"), of(4, null, "COMPLETED"), of(5, "2026-06-30", "EXPIRED")], "2026-06-16");
  expect(found.map(({ execution }) => execution.id)).toEqual([2, 1]);
});
