"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { AuthLink } from "@/components/auth/auth-link";
import { FormAlert, FormField } from "@/components/common/form-field";
import { PasswordInput } from "@/components/common/password-input";
import { Button } from "@/components/ui/button";
import { useResetPassword } from "@/features/auth/queries";
import { resetPasswordSchema, type ResetPasswordValues } from "@/features/auth/schemas";
import { ApiError } from "@/lib/api-client";
import { showApiError } from "@/lib/form-errors";
import { useHydrated } from "@/lib/use-hydrated";
import { vi } from "@/messages/vi";

export function ResetPasswordForm({ token }: { token: string }) {
  const form = useForm<ResetPasswordValues>({ resolver: zodResolver(resetPasswordSchema) });
  const { errors } = form.formState;
  const reset = useResetPassword();
  const hydrated = useHydrated();
  const submit = form.handleSubmit((values) =>
    reset.mutate({ ...values, token }, { onError: (error) => showApiError(form, error) }));

  if (!token || (reset.error instanceof ApiError && reset.error.code === "INVALID_RESET_TOKEN")) {
    return (
      <div className="text-sm">
        <FormAlert>{vi.auth.resetLinkInvalid}</FormAlert>
        <div className="mt-2"><AuthLink href="/forgot-password">{vi.auth.requestNewLink}</AuthLink></div>
      </div>
    );
  }
  return (
    <form method="post" noValidate onSubmit={submit} className="flex flex-col gap-4">
      <FormAlert>{errors.root?.message}</FormAlert>
      <FormField label={vi.auth.newPassword} hint={vi.auth.passwordHint} error={errors.newPassword?.message}>
        {(control) => <PasswordInput {...control} {...form.register("newPassword")} autoComplete="new-password" />}
      </FormField>
      <FormField label={vi.auth.confirmPassword} error={errors.confirmPassword?.message}>
        {(control) => <PasswordInput {...control} {...form.register("confirmPassword")} autoComplete="new-password" />}
      </FormField>
      <Button type="submit" disabled={!hydrated} loading={reset.isPending || reset.isSuccess} className="w-full">{vi.auth.saveNewPassword}</Button>
    </form>
  );
}
