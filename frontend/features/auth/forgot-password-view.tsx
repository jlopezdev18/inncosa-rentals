'use client';

import { Alert, Anchor, Button, Card, Stack, Text, Title } from '@mantine/core';
import { useForm } from '@mantine/form';
import { IconAlertCircle, IconArrowLeft, IconMailForward } from '@tabler/icons-react';
import { useMutation } from '@tanstack/react-query';
import Link from 'next/link';
import { phoneValidator } from '@/components/phone-input/phone';
import { PhoneInput } from '@/components/phone-input/phone-input';

import { authApi } from './api';
import { AuthLayout } from './auth-layout';

export function ForgotPasswordView() {
  const form = useForm({ mode: 'uncontrolled', initialValues: { phone: '' }, validate: { phone: phoneValidator('celular') } });
  const request = useMutation({ mutationFn: (phone: string) => authApi.requestPasswordReset(phone.trim()) });

  return (
    <AuthLayout>
      <Card withBorder padding="xl">
        <Stack gap="md">
          <div>
            <Title order={1} size="h2">Recuperar contraseña</Title>
            <Text c="dimmed" size="sm">
              Te enviaremos un enlace al correo registrado en tu usuario para que elijas una contraseña nueva.
            </Text>
          </div>
          {request.isSuccess ? (
            <Alert color="green" icon={<IconMailForward size={18} />} title="Revisa tu correo" role="status">
              Si ese celular tiene un correo registrado, te llegará un enlace en unos minutos. Vence en 30 minutos.
              Revisa también la carpeta de spam.
            </Alert>
          ) : (
            <form onSubmit={form.onSubmit((values) => { if (!request.isPending) request.mutate(values.phone); })} noValidate>
              <Stack gap="md">
                {request.isError ? (
                  <Alert color="red" icon={<IconAlertCircle size={18} />} role="alert">{request.error.message}</Alert>
                ) : null}
                <PhoneInput label="Celular" autoComplete="username"
                  required autoFocus key={form.key('phone')} {...form.getInputProps('phone')} />
                <Button type="submit" size="md" fullWidth loading={request.isPending}>Enviar enlace</Button>
              </Stack>
            </form>
          )}
          <Text size="sm" c="dimmed">
            ¿Eres empleado y no tienes correo registrado? Pide al administrador una contraseña temporal.
          </Text>
          <Anchor component={Link} href="/login" size="sm">
            <IconArrowLeft size={14} style={{ verticalAlign: 'middle' }} aria-hidden /> Volver a iniciar sesión
          </Anchor>
        </Stack>
      </Card>
    </AuthLayout>
  );
}
