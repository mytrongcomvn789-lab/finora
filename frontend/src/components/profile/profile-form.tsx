"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { FormAlert, FormField } from "@/components/common/form-field";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import type { CurrentUser } from "@/features/auth/types";
import { useUpdateProfile } from "@/features/profile/queries";
import { profileSchema, type ProfileValues } from "@/features/profile/schemas";
import { showApiError } from "@/lib/form-errors";
import { vi } from "@/messages/vi";

export function ProfileForm({ user }: { user: CurrentUser }) {
  const form = useForm<ProfileValues>({ resolver: zodResolver(profileSchema), defaultValues: { fullName: user.fullName } });
  const { errors } = form.formState;
  const update = useUpdateProfile();
  const submit = form.handleSubmit((values) =>
    update.mutate(values, {
      onSuccess: ({ fullName }) => {
        form.reset({ fullName });
        toast.success(vi.profile.saved);
      },
      onError: (error) => showApiError(form, error),
    }));

  return (
    <form method="post" noValidate onSubmit={submit} className="flex max-w-md flex-col gap-4">
      <FormAlert>{errors.root?.message}</FormAlert>
      <FormField label={vi.auth.fullName} error={errors.fullName?.message}>
        {(control) => <Input {...control} {...form.register("fullName")} autoComplete="name" />}
      </FormField>
      <FormField label={vi.auth.email} hint={vi.profile.emailHint}>
        {(control) => <Input {...control} type="email" value={user.email} readOnly className="text-muted-foreground" />}
      </FormField>
      <Button type="submit" loading={update.isPending} className="self-start">{vi.common.save}</Button>
    </form>
  );
}
