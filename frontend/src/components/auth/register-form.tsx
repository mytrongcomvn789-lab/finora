"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { FormAlert, FormField } from "@/components/common/form-field";
import { PasswordInput } from "@/components/common/password-input";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { useRegister } from "@/features/auth/queries";
import { registerSchema, type RegisterValues } from "@/features/auth/schemas";
import { showApiError } from "@/lib/form-errors";
import { useHydrated } from "@/lib/use-hydrated";
import { vi } from "@/messages/vi";

export function RegisterForm() {
  const form = useForm<RegisterValues>({ resolver: zodResolver(registerSchema) });
  const { errors } = form.formState;
  const register = useRegister();
  const hydrated = useHydrated();
  const submit = form.handleSubmit((values) =>
    register.mutate(values, { onError: (error) => showApiError(form, error, { EMAIL_ALREADY_USED: "email" }) }));

  return (
    <form method="post" noValidate onSubmit={submit} className="flex flex-col gap-4">
      <FormAlert>{errors.root?.message}</FormAlert>
      <FormField label={vi.auth.fullName} error={errors.fullName?.message}>
        {(control) => <Input {...control} {...form.register("fullName")} autoComplete="name" />}
      </FormField>
      <FormField label={vi.auth.email} error={errors.email?.message}>
        {(control) => <Input {...control} {...form.register("email")} type="email" autoComplete="email" />}
      </FormField>
      <FormField label={vi.auth.password} hint={vi.auth.passwordHint} error={errors.password?.message}>
        {(control) => <PasswordInput {...control} {...form.register("password")} autoComplete="new-password" />}
      </FormField>
      <FormField label={vi.auth.confirmPassword} error={errors.confirmPassword?.message}>
        {(control) => <PasswordInput {...control} {...form.register("confirmPassword")} autoComplete="new-password" />}
      </FormField>
      <Button type="submit" disabled={!hydrated} loading={register.isPending || register.isSuccess} className="w-full">{vi.auth.register}</Button>
    </form>
  );
}
