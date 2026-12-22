import { expect, it } from "vitest";
import { NAV } from "@/components/layout/nav-items";
import { afterLoginUrl } from "./navigation";
import { isPrivatePath } from "./private-paths";

const ORIGIN = "https://finora.example";

it("quay lại đúng trang đang mở", () =>
  expect(afterLoginUrl("/transactions?type=INCOME", ORIGIN)).toBe(`${ORIGIN}/transactions?type=INCOME`));

it.each([null, "", "https://evil.example", "//evil.example", "/\\evil.example", "/\t/evil.example", "javascript:alert(1)"])(
  "không đi ra ngoài trang web: %j",
  (next) => expect(afterLoginUrl(next, ORIGIN)).toBe(`${ORIGIN}/dashboard`),
);

it("đường dẫn bắt đầu bằng // sau khi chuẩn hoá vẫn ở trong trang web", () =>
  expect(new URL(afterLoginUrl("/.//evil.example", ORIGIN), ORIGIN).origin).toBe(ORIGIN));

it("mọi mục điều hướng đều cần đăng nhập", () => {
  for (const { href } of Object.values(NAV)) expect(isPrivatePath(href), href).toBe(true);
  for (const path of ["/", "/login", "/register", "/khong-co", "/dashboardx"]) expect(isPrivatePath(path), path).toBe(false);
});
