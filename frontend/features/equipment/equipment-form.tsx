'use client';

import { Alert, Box, Button, Card, Group, NumberInput, SimpleGrid, Stack, Text, Textarea, TextInput, Title } from '@mantine/core';
import { useForm } from '@mantine/form';
import { notifications } from '@mantine/notifications';
import { IconAlertCircle, IconArrowLeft, IconCheck, IconDeviceFloppy } from '@tabler/icons-react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useState } from 'react';
import { useAuth } from '@/features/auth/auth-context';
import { reportKeys } from '@/features/reports/queries';
import { calendarKeys } from '@/features/calendar/queries';
import { photosApi } from '@/features/photos/api';
import { EquipmentMainPhoto, equipmentPhotoKey } from '@/features/photos/equipment-main-photo';
import { PhotoFilePicker } from '@/features/photos/photo-file-picker';
import { usePhotoSelection } from '@/features/photos/use-photo-selection';

import { equipmentApi } from './api';
import { EquipmentStatusBadge } from './equipment-status-badge';
import { EquipmentStatusControl } from './equipment-status-control';
import { equipmentKeys } from './queries';
import type { Equipment, EquipmentRequest } from './types';

type FormValues = {
  name: string;
  description: string;
  brand: string;
  model: string;
  year: number | string;
};

class EquipmentPhotoError extends Error {}

export function EquipmentForm({ equipment }: { equipment?: Equipment }) {
  const { can } = useAuth();
  const canEdit = can('EQUIPMENT_EDIT');
  const router = useRouter();
  const queryClient = useQueryClient();
  const [currentEquipment, setCurrentEquipment] = useState(equipment);
  const photo = usePhotoSelection();
  const editing = Boolean(currentEquipment);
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
    mutationFn: async (values: EquipmentRequest) => {
      const saved = currentEquipment
        ? await equipmentApi.update(currentEquipment.id, values)
        : await equipmentApi.create(values);
      // Keep the created identity if storage fails, so retrying cannot create another machine.
      setCurrentEquipment(saved);
      queryClient.setQueryData(equipmentKeys.detail(saved.id), saved);
      await queryClient.invalidateQueries({ queryKey: equipmentKeys.list, refetchType: 'none' });
      if (!photo.prepared) return saved;
      try {
        await photosApi.upload({ kind: 'equipment', equipmentId: saved.id }, photo.prepared);
        await queryClient.invalidateQueries({ queryKey: equipmentPhotoKey(saved.id) });
        return await equipmentApi.find(saved.id);
      } catch (error) {
        throw new EquipmentPhotoError(error instanceof Error ? error.message : 'No pudimos confirmar la fotografía.');
      }
    },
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
      notifications.show({ title: error instanceof EquipmentPhotoError ? 'La máquina quedó guardada; falta confirmar la foto' : 'No pudimos guardar la máquina', message: error.message, color: 'red' });
    },
  });

  function submit(values: FormValues) {
    if (mutation.isPending || photo.preparing || (photo.file && !photo.prepared)) return;
    mutation.reset();
    mutation.mutate({
      name: values.name.trim(),
      description: values.description.trim(),
      brand: values.brand.trim() || null,
      model: values.model.trim() || null,
      year: values.year === '' ? null : Number(values.year),
    });
  }

  return (
    <Stack gap="lg" maw={860} mx="auto">
      <Box>
        <Button component={Link} href="/equipment" variant="subtle" size="xs" leftSection={<IconArrowLeft size={16} />} mb="md" disabled={mutation.isPending}>Volver a máquinas</Button>
        <Title order={1} size="h2">{!canEdit ? 'Estado de la máquina' : editing ? 'Editar máquina' : 'Nueva máquina'}</Title>
        <Text c="dimmed">
          {!canEdit ? `${currentEquipment?.code ?? ''} ${currentEquipment?.name ?? ''}`.trim()
            : editing ? 'Actualiza los datos del equipo.' : 'Registra un equipo en el inventario de la ferretería.'}
        </Text>
      </Box>
      {canEdit ? <Card withBorder padding="lg">
        <form onSubmit={form.onSubmit(submit)} noValidate>
          <Stack gap="lg">
            {currentEquipment ? (
              <Group justify="space-between"><Text fw={600} c="dark">{currentEquipment.code}</Text><EquipmentStatusBadge status={currentEquipment.displayStatus} /></Group>
            ) : (
              <Text size="sm" c="dimmed">El código se asigna automáticamente al guardar.</Text>
            )}
            <Text size="sm" c="dimmed">Los campos con * son obligatorios.</Text>
            {mutation.isError ? (
              <Alert color="red" title={mutation.error instanceof EquipmentPhotoError ? 'La máquina quedó guardada; falta confirmar la foto' : 'No se guardaron los cambios'} icon={<IconAlertCircle size={18} />} role="alert">
                {mutation.error.message}
                {mutation.error instanceof EquipmentPhotoError ? <Text size="sm" mt="xs">Reintenta guardar para subir la fotografía. No se creará otra máquina.</Text> : null}
              </Alert>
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
            {currentEquipment ? <EquipmentMainPhoto equipmentId={currentEquipment.id} /> : null}
            <PhotoFilePicker selection={photo} label="Foto principal (opcional)" disabled={mutation.isPending} />
            {currentEquipment?.mainPhotoKey && photo.prepared ? <Text size="sm" c="dimmed">La foto vigente se conservará hasta confirmar su reemplazo.</Text> : null}
            <Group justify="flex-end" pt="sm">
              <Button component={Link} href="/equipment" variant="default" disabled={mutation.isPending}>Cancelar</Button>
              <Button type="submit" leftSection={<IconDeviceFloppy size={18} />} loading={mutation.isPending}
                disabled={photo.preparing || Boolean(photo.file && !photo.prepared)}>
                {editing ? 'Guardar cambios' : 'Guardar máquina'}
              </Button>
            </Group>
          </Stack>
        </form>
      </Card> : null}
      {currentEquipment && can('EQUIPMENT_STATUS') ? <EquipmentStatusControl equipment={currentEquipment} onChange={setCurrentEquipment} /> : null}
    </Stack>
  );
}
