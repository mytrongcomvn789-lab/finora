"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { FormAlert, FormField, FormNotice } from "@/components/common/form-field";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { useForgotPassword } from "@/features/auth/queries";
import { forgotPasswordSchema, type ForgotPasswordValues } from "@/features/auth/schemas";
import { showApiError } from "@/lib/form-errors";
import { useHydrated } from "@/lib/use-hydrated";
import { vi } from "@/messages/vi";

export function ForgotPasswordForm() {
  const form = useForm<ForgotPasswordValues>({ resolver: zodResolver(forgotPasswordSchema) });
  const { errors } = form.formState;
  const forgot = useForgotPassword();
  const hydrated = useHydrated();
  const submit = form.handleSubmit((values) => forgot.mutate(values, { onError: (error) => showApiError(form, error) }));

  // Cùng một thông điệp dù email có tồn tại hay không
  if (forgot.isSuccess) return <FormNotice>{vi.auth.resetLinkSent}</FormNotice>;
  return (
    <form method="post" noValidate onSubmit={submit} className="flex flex-col gap-4">
      <p className="text-sm text-muted-foreground">{vi.auth.forgotIntro}</p>
      <FormAlert>{errors.root?.message}</FormAlert>
      <FormField label={vi.auth.email} error={errors.email?.message}>
        {(control) => <Input {...control} {...form.register("email")} type="email" autoComplete="email" />}
      </FormField>
      <Button type="submit" disabled={!hydrated} loading={forgot.isPending} className="w-full">{vi.auth.sendResetLink}</Button>
    </form>
  );
}
