import type { Metadata } from "next";
import { PageHeader } from "@/components/layout/page-header";
import { ProfileView } from "@/components/profile/profile-view";
import { vi } from "@/messages/vi";

export const metadata: Metadata = { title: vi.nav.profile };

export default function ProfilePage() {
  return (
    <>
      <PageHeader title={vi.nav.profile} titleInTopbar />
      <ProfileView />
    </>
  );
}
