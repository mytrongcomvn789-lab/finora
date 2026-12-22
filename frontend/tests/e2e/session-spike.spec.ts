import { expect, test } from "@playwright/test";

/** Đi trọn đường trình duyệt → Next.js → Spring Boot → PostgreSQL. Xoá cùng trang /spike. */
test("đăng nhập, giữ phiên, đăng xuất", async ({ page, context }) => {
  await page.goto("/spike");
  // Next.js dev cũng có một role="status" (nhãn "Compiling..."), nên chỉ lấy ô kết quả của trang
  const result = page.locator("main").getByRole("status");
  const click = (name: string) => page.getByRole("button", { name }).click();

  await click("Đăng nhập");
  await expect(result).toContainText("Thành công");

  const cookies = Object.fromEntries((await context.cookies()).map((cookie) => [cookie.name, cookie]));
  expect(cookies.FINORA_SESSION).toMatchObject({ httpOnly: true, sameSite: "Lax", path: "/", domain: "localhost" });
  expect(cookies["XSRF-TOKEN"]).toMatchObject({ httpOnly: false, sameSite: "Lax", path: "/" });

  await page.reload();
  await click("Xem phiên");
  await expect(result).toContainText('"userId": 7');
  await expect(result).toContainText('"viaTrustedProxy": true');

  // CSRF hỏng: client tự lấy mã mới rồi gửi lại
  await context.addCookies([{ name: "XSRF-TOKEN", value: "", domain: "localhost", path: "/", expires: 1 }]);
  await click("Đăng xuất");
  await expect(result).toContainText("Thành công");

  // Dùng lại cookie phiên cũ cũng không vào được
  const replay = await page.request.get("/api/v1/spike/me", { headers: { Cookie: `FINORA_SESSION=${cookies.FINORA_SESSION.value}` } });
  expect(replay.status()).toBe(401);

  await click("Xem phiên");
  await page.waitForURL("**/login?next=%2Fspike");
});

test("không giả được IP qua Next.js và không lộ khoá proxy", async ({ page }) => {
  await page.goto("/spike");
  await page.getByRole("button", { name: "Đăng nhập" }).click();
  await expect(page.getByRole("status")).toContainText("Thành công");
  const response = await page.request.get("/api/v1/spike/me", {
    headers: { "X-Finora-Client-IP": "203.0.113.99", "X-Finora-Proxy-Secret": "doan" },
  });
  const body = await response.json();
  expect(body.clientIp).not.toBe("203.0.113.99");
  expect(body.viaTrustedProxy).toBe(true);
  expect(Object.keys(response.headers()).filter((name) => /finora|middleware/.test(name))).toEqual([]);
});
