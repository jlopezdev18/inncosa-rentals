'use client';

import { Alert, Anchor, Button, Card, PasswordInput, Stack, Text, Title } from '@mantine/core';
import { useForm } from '@mantine/form';
import { IconAlertCircle, IconDeviceMobile, IconLock, IconLogin2 } from '@tabler/icons-react';
import { useMutation } from '@tanstack/react-query';
import Link from 'next/link';
import { useRouter, useSearchParams } from 'next/navigation';
import { phoneValidator } from '@/components/phone-input/phone';
import { PhoneInput } from '@/components/phone-input/phone-input';

import { authApi } from './api';
import { useAuth } from './auth-context';
import { safeNextPath } from './auth-gate';
import { AuthLayout } from './auth-layout';

export function LoginView() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const { signedIn } = useAuth();
  const form = useForm({
    mode: 'uncontrolled',
    initialValues: { phone: '', password: '' },
    validate: {
      phone: phoneValidator('celular'),
      password: (value) => value ? null : 'Escribe tu contraseña.',
    },
  });

  const login = useMutation({
    mutationFn: (values: { phone: string; password: string }) => authApi.login(values.phone.trim(), values.password),
    onSuccess: (user) => {
      signedIn(user);
      router.replace(user.mustChangePassword ? '/change-password' : safeNextPath(searchParams.get('next')));
    },
    onError: () => form.setFieldValue('password', ''),
  });

  return (
    <AuthLayout>
      <Card withBorder padding="xl">
        <form onSubmit={form.onSubmit((values) => { if (!login.isPending) login.mutate(values); })} noValidate>
          <Stack gap="md">
            <div>
              <Title order={1} size="h2">Iniciar sesión</Title>
              <Text c="dimmed" size="sm">Entra con tu número de celular y tu contraseña.</Text>
            </div>
            {login.isError ? (
              <Alert color="red" icon={<IconAlertCircle size={18} />} role="alert">{login.error.message}</Alert>
            ) : null}
            <PhoneInput label="Celular" autoComplete="username"
              size="md" leftSection={<IconDeviceMobile size={18} aria-hidden />} required autoFocus key={form.key('phone')} {...form.getInputProps('phone')} />
            <PasswordInput label="Contraseña" autoComplete="current-password" required
              size="md" leftSection={<IconLock size={18} aria-hidden />}
              key={form.key('password')} {...form.getInputProps('password')} />
            <Button type="submit" size="md" fullWidth loading={login.isPending} leftSection={<IconLogin2 size={18} />}>
              Entrar
            </Button>
            <Anchor component={Link} href="/forgot-password" size="sm" ta="center">¿Olvidaste tu contraseña?</Anchor>
          </Stack>
        </form>
      </Card>
    </AuthLayout>
  );
}
