import { useSyncExternalStore } from "react";

const noSubscription = () => () => {};

/** `false` khi render trên server và lúc trang chưa chạy được JavaScript. */
export function useHydrated(): boolean {
  return useSyncExternalStore(noSubscription, () => true, () => false);
}
