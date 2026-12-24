'use client';

import { PasswordInput } from '@mantine/core';
import type { UseFormReturnType } from '@mantine/form';

import { MIN_PASSWORD_LENGTH } from './types';

type Values = { newPassword: string; confirmPassword: string };

/** New password plus confirmation, shared by the change and reset screens. */
export function NewPasswordFields<T extends Values>({ form }: { form: UseFormReturnType<T> }) {
  return (
    <>
      <PasswordInput label="Nueva contraseña" description={`Al menos ${MIN_PASSWORD_LENGTH} caracteres.`}
        autoComplete="new-password" required key={form.key('newPassword')} {...form.getInputProps('newPassword')} />
      <PasswordInput label="Repite la nueva contraseña" autoComplete="new-password" required
        key={form.key('confirmPassword')} {...form.getInputProps('confirmPassword')} />
    </>
  );
}

export function validateConfirmation(value: string, values: Values) {
  if (!value) return 'Repite la nueva contraseña.';
  return value === values.newPassword ? null : 'Las contraseñas no coinciden.';
}
