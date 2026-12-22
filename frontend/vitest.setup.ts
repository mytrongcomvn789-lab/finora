import "@testing-library/jest-dom/vitest";
import { cleanup } from "@testing-library/react";
import { afterEach } from "vitest";

afterEach(cleanup);

// jsdom chưa có các hàm này của <dialog> và popover. Test chạy bằng môi trường node thì không có DOM.
if (typeof window !== "undefined") {
  HTMLDialogElement.prototype.showModal ??= function () { this.open = true; };
  HTMLDialogElement.prototype.close ??= function () { this.open = false; };
  HTMLElement.prototype.hidePopover ??= () => {};
}
