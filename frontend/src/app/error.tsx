"use client";

import { CrashPage } from "@/components/common/crash-page";

export default function RootError(props: React.ComponentProps<typeof CrashPage>) {
  return <main><CrashPage {...props} /></main>;
}
