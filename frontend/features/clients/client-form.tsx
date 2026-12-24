'use client';

import { Alert, Box, Button, Card, Group, SimpleGrid, Stack, Text, Textarea, TextInput, Title } from '@mantine/core';
import { useForm } from '@mantine/form';
import { notifications } from '@mantine/notifications';
import { IconAlertCircle, IconArrowLeft, IconCheck, IconDeviceFloppy } from '@tabler/icons-react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { normalizePhone, phoneValidator } from '@/components/phone-input/phone';
import { PhoneInput } from '@/components/phone-input/phone-input';
import { reportKeys } from '@/features/reports/queries';

import { clientsApi } from './api';
import { clientKeys } from './queries';
import type { Client, ClientRequest } from './types';

type FormValues = { [Field in keyof ClientRequest]: string };

function required(value: string, label: string, maximum: number) {
  if (!value.trim()) return `Escribe ${label.toLowerCase()}.`;
  return value.trim().length > maximum ? `Admite hasta ${maximum} caracteres.` : null;
}

export function ClientForm({ client }: { client?: Client }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const editing = Boolean(client);
  const form = useForm<FormValues>({
    mode: 'uncontrolled',
    initialValues: {
      name: client?.name ?? '', identityNumber: client?.identityNumber ?? '',
      phone: client?.phone ?? '', address: client?.address ?? '', rtn: client?.rtn ?? '',
      email: client?.email ?? '', notes: client?.notes ?? '',
    },
    validateInputOnBlur: true,
    validate: {
      name: (value) => required(value, 'El nombre', 120),
      identityNumber: (value) => required(value, 'La identidad', 30),
      phone: phoneValidator('teléfono'),
      address: (value) => value.trim().length > 500 ? 'La dirección admite hasta 500 caracteres.' : null,
      rtn: (value) => value.trim().length > 30 ? 'El RTN admite hasta 30 caracteres.' : null,
      email: (value) => !value.trim() ? null : value.trim().length > 254
        ? 'El correo admite hasta 254 caracteres.'
        : /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value.trim()) ? null : 'Escribe un correo válido.',
      notes: (value) => value.trim().length > 2000 ? 'Las notas admiten hasta 2000 caracteres.' : null,
    },
  });

  const mutation = useMutation({
    mutationFn: (values: ClientRequest) => client ? clientsApi.update(client.id, values) : clientsApi.create(values),
    onSuccess: async (saved) => {
      queryClient.setQueryData(clientKeys.detail(saved.id), saved);
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: clientKeys.lists, refetchType: 'none' }),
        queryClient.invalidateQueries({ queryKey: reportKeys.all }),
      ]);
      notifications.show({
        title: editing ? 'Cambios guardados' : 'Cliente registrado', message: saved.name,
        color: 'green', icon: <IconCheck size={18} />,
      });
      router.push('/clients');
    },
    onError: (error) => {
      notifications.show({ title: 'No pudimos guardar el cliente', message: error.message, color: 'red' });
    },
  });

  function submit(values: FormValues) {
    if (mutation.isPending) return;
    mutation.reset();
    mutation.mutate({
      name: values.name.trim(), identityNumber: values.identityNumber.trim(),
      phone: normalizePhone(values.phone) ?? values.phone.trim(), address: values.address.trim() || null,
      rtn: values.rtn.trim() || null, email: values.email.trim() || null, notes: values.notes.trim() || null,
    });
  }

  return (
    <Stack gap="lg" maw={860} mx="auto">
      <Box>
        <Button component={Link} href="/clients" variant="subtle" size="xs" leftSection={<IconArrowLeft size={16} />} mb="md" disabled={mutation.isPending}>Volver a clientes</Button>
        <Title order={1} size="h2">{editing ? 'Editar cliente' : 'Nuevo cliente'}</Title>
        <Text c="dimmed">{editing ? 'Actualiza los datos de contacto del cliente.' : 'Registra los datos del cliente para sus próximas rentas.'}</Text>
      </Box>
      <Card withBorder padding="lg">
        <form onSubmit={form.onSubmit(submit)} noValidate>
          <Stack gap="lg">
            <Text size="sm" c="dimmed">Los campos con * son obligatorios.</Text>
            {mutation.isError ? (
              <Alert color="red" title="No se guardaron los cambios" icon={<IconAlertCircle size={18} />} role="alert">{mutation.error.message}</Alert>
            ) : null}
            <TextInput label="Nombre" placeholder="Ej. Ana Rivera" withAsterisk maxLength={120} autoComplete="name"
              key={form.key('name')} {...form.getInputProps('name')} disabled={mutation.isPending} />
            <SimpleGrid cols={{ base: 1, sm: 2 }}>
              <TextInput label="Identidad" placeholder="Número de identidad" withAsterisk maxLength={30}
                key={form.key('identityNumber')} {...form.getInputProps('identityNumber')} disabled={mutation.isPending} />
              <PhoneInput label="Teléfono" withAsterisk autoComplete="tel-national"
                key={form.key('phone')} {...form.getInputProps('phone')} disabled={mutation.isPending} />
            </SimpleGrid>
            <Textarea label="Dirección" placeholder="Barrio, calle y referencias (opcional)" maxLength={500} minRows={3} autosize autoComplete="street-address"
              key={form.key('address')} {...form.getInputProps('address')} disabled={mutation.isPending} />
            <SimpleGrid cols={{ base: 1, sm: 2 }}>
              <TextInput label="RTN" placeholder="Opcional" maxLength={30}
                key={form.key('rtn')} {...form.getInputProps('rtn')} disabled={mutation.isPending} />
              <TextInput label="Correo electrónico" placeholder="Opcional" maxLength={254} type="email" autoComplete="email"
                key={form.key('email')} {...form.getInputProps('email')} disabled={mutation.isPending} />
            </SimpleGrid>
            <Textarea label="Notas" placeholder="Información adicional del cliente (opcional)" maxLength={2000} minRows={3} autosize
              key={form.key('notes')} {...form.getInputProps('notes')} disabled={mutation.isPending} />
            <Group justify="flex-end" pt="sm">
              <Button component={Link} href="/clients" variant="default" disabled={mutation.isPending}>Cancelar</Button>
              <Button type="submit" leftSection={<IconDeviceFloppy size={18} />} loading={mutation.isPending}>
                {editing ? 'Guardar cambios' : 'Guardar cliente'}
              </Button>
            </Group>
          </Stack>
        </form>
      </Card>
    </Stack>
  );
}
