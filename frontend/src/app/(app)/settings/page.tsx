import type { Metadata } from "next";
import { PageHeader } from "@/components/layout/page-header";
import { SettingsView } from "@/components/settings/settings-view";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.nav.settings };

export default function SettingsPage() {
  return (
    <>
      <PageHeader title={vi.nav.settings} titleInTopbar />
      <SettingsView />
    </>
  );
}
