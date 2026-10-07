'use client';

import { Alert, Box, Button, Card, Group, NumberInput, SimpleGrid, Stack, Text, Textarea, TextInput, Title } from '@mantine/core';
import { useForm } from '@mantine/form';
import { notifications } from '@mantine/notifications';
import { IconAlertCircle, IconArrowLeft, IconCheck, IconDeviceFloppy } from '@tabler/icons-react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { reportKeys } from '@/features/reports/queries';
import { calendarKeys } from '@/features/calendar/queries';

import { equipmentApi } from './api';
import { EquipmentStatusBadge } from './equipment-status-badge';
import { equipmentKeys } from './queries';
import type { Equipment, EquipmentRequest } from './types';

type FormValues = {
  name: string;
  description: string;
  brand: string;
  model: string;
  year: number | string;
};

export function EquipmentForm({ equipment }: { equipment?: Equipment }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const editing = Boolean(equipment);
  const maximumYear = new Date().getUTCFullYear() + 1;
  const form = useForm<FormValues>({
    mode: 'uncontrolled',
    initialValues: {
      name: equipment?.name ?? '',
      description: equipment?.description ?? '',
      brand: equipment?.brand ?? '',
      model: equipment?.model ?? '',
      year: equipment?.year ?? '',
    },
    validateInputOnBlur: true,
    validate: {
      name: (value) => !value.trim() ? 'Escribe el nombre de la máquina.' : value.length > 120 ? 'El nombre admite hasta 120 caracteres.' : null,
      description: (value) => value.trim() ? null : 'Escribe una descripción de la máquina.',
      brand: (value) => value.length > 120 ? 'La marca admite hasta 120 caracteres.' : null,
      model: (value) => value.length > 120 ? 'El modelo admite hasta 120 caracteres.' : null,
      year: (value) => value === '' || (Number.isInteger(Number(value)) && Number(value) >= 1900 && Number(value) <= maximumYear)
        ? null : `Usa un año entre 1900 y ${maximumYear}.`,
    },
  });

  const mutation = useMutation({
    mutationFn: (values: EquipmentRequest) => equipment
      ? equipmentApi.update(equipment.id, values)
      : equipmentApi.create(values),
    onSuccess: async (saved) => {
      queryClient.setQueryData(equipmentKeys.detail(saved.id), saved);
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: equipmentKeys.list, refetchType: 'none' }),
        queryClient.invalidateQueries({ queryKey: reportKeys.all }),
        queryClient.invalidateQueries({ queryKey: calendarKeys.all }),
      ]);
      notifications.show({
        title: editing ? 'Cambios guardados' : 'Máquina registrada',
        message: `${saved.name} · ${saved.code}`,
        color: 'green',
        icon: <IconCheck size={18} />,
      });
      router.push('/equipment');
    },
    onError: (error) => {
      notifications.show({ title: 'No pudimos guardar la máquina', message: error.message, color: 'red' });
    },
  });

  function submit(values: FormValues) {
    mutation.reset();
    mutation.mutate({
      name: values.name.trim(),
      description: values.description.trim(),
      brand: values.brand.trim() || null,
      model: values.model.trim() || null,
      year: values.year === '' ? null : Number(values.year),
      mainPhotoKey: equipment?.mainPhotoKey ?? null,
    });
  }

  return (
    <Stack gap="lg" maw={860} mx="auto">
      <Box>
        <Button component={Link} href="/equipment" variant="subtle" size="xs" leftSection={<IconArrowLeft size={16} />} mb="md" disabled={mutation.isPending}>Volver a máquinas</Button>
        <Title order={1} size="h2">{editing ? 'Editar máquina' : 'Nueva máquina'}</Title>
        <Text c="dimmed">{editing ? 'Actualiza los datos del equipo.' : 'Registra un equipo en el inventario de la ferretería.'}</Text>
      </Box>
      <Card withBorder padding="lg">
        <form onSubmit={form.onSubmit(submit)} noValidate>
          <Stack gap="lg">
            {equipment ? (
              <Group justify="space-between"><Text fw={600} c="blue">{equipment.code}</Text><EquipmentStatusBadge status={equipment.status} /></Group>
            ) : (
              <Text size="sm" c="dimmed">El código se asigna automáticamente al guardar.</Text>
            )}
            <Text size="sm" c="dimmed">Los campos con * son obligatorios.</Text>
            {mutation.isError ? (
              <Alert color="red" title="No se guardaron los cambios" icon={<IconAlertCircle size={18} />} role="alert">{mutation.error.message}</Alert>
            ) : null}
            <TextInput
              label="Nombre" placeholder="Ej. Taladro percutor" withAsterisk maxLength={120}
              key={form.key('name')} {...form.getInputProps('name')} disabled={mutation.isPending}
            />
            <Textarea
              label="Descripción" placeholder="Describe las características y el uso del equipo." withAsterisk
              minRows={4} autosize key={form.key('description')} {...form.getInputProps('description')} disabled={mutation.isPending}
            />
            <SimpleGrid cols={{ base: 1, sm: 2 }}>
              <TextInput label="Marca" placeholder="Ej. Bosch" maxLength={120} key={form.key('brand')} {...form.getInputProps('brand')} disabled={mutation.isPending} />
              <TextInput label="Modelo" placeholder="Ej. GSB 13 RE" maxLength={120} key={form.key('model')} {...form.getInputProps('model')} disabled={mutation.isPending} />
            </SimpleGrid>
            <NumberInput
              label="Año" placeholder="Opcional" description={`Entre 1900 y ${maximumYear}.`}
              min={1900} max={maximumYear} allowDecimal={false} allowNegative={false} clampBehavior="none"
              key={form.key('year')} {...form.getInputProps('year')} disabled={mutation.isPending}
            />
            <Group justify="flex-end" pt="sm">
              <Button component={Link} href="/equipment" variant="default" disabled={mutation.isPending}>Cancelar</Button>
              <Button type="submit" leftSection={<IconDeviceFloppy size={18} />} loading={mutation.isPending}>
                {editing ? 'Guardar cambios' : 'Guardar máquina'}
              </Button>
            </Group>
          </Stack>
        </form>
      </Card>
    </Stack>
  );
}
