import { readFileSync } from "node:fs";
import { expect, it } from "vitest";
import { CATEGORY_ICONS } from "./icon-options";

it("trùng danh sách icon backend chấp nhận", () => {
  const java = readFileSync("../backend/src/main/java/vn/finora/category/service/CategoryIcons.java", "utf8");
  const allowed = [...java.slice(java.indexOf("Set.of(")).matchAll(/"([a-z0-9-]+)"/g)].map(([, name]) => name);
  expect(allowed.length).toBeGreaterThan(40);
  expect(Object.keys(CATEGORY_ICONS).sort()).toEqual(allowed.sort());
});
