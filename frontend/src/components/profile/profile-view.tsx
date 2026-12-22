"use client";

import { Avatar } from "@/components/common/avatar";
import { ErrorState, SkeletonBlock } from "@/components/common/states";
import { Card } from "@/components/ui/card";
import { useCurrentUser } from "@/features/auth/queries";
import { vi } from "@/messages/vi";
import { ChangePasswordForm } from "./change-password-form";
import { ProfileForm } from "./profile-form";

export function ProfileView() {
  const user = useCurrentUser();
  if (user.isPending) {
    return <div className="flex max-w-3xl flex-col gap-6"><SkeletonBlock className="h-80" /><SkeletonBlock className="h-96" /></div>;
  }
  if (!user.data) return <ErrorState message={user.error?.message ?? vi.errors.unexpected} onRetry={() => user.refetch()} />;
  return (
    <div className="flex max-w-3xl flex-col gap-6">
      <Card title={vi.profile.info}>
        <div className="mb-6 flex items-center gap-4">
          <Avatar initials={user.data.initials} className="size-16 text-xl" />
          <p className="min-w-0 font-medium break-words">{user.data.fullName}</p>
        </div>
        <ProfileForm user={user.data} />
      </Card>
      <Card title={vi.profile.changePassword} description={vi.profile.changePasswordHint}>
        <ChangePasswordForm email={user.data.email} />
      </Card>
    </div>
  );
}
