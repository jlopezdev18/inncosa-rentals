'use client';

import { Alert, Card, Group, SegmentedControl, Stack, Text, Title } from '@mantine/core';
import { notifications } from '@mantine/notifications';
import { IconCheck, IconInfoCircle } from '@tabler/icons-react';
import { useMutation, useQueryClient } from '@tanstack/react-query';

import { calendarKeys } from '@/features/calendar/queries';
import { reportKeys } from '@/features/reports/queries';

import { equipmentApi } from './api';
import { EquipmentPeriods } from './equipment-periods';
import { EquipmentStatusBadge } from './equipment-status-badge';
import { equipmentKeys } from './queries';
import {
  equipmentStatuses,
  manualEquipmentStatuses,
  type Equipment,
  type ManualEquipmentStatus,
} from './types';

const descriptions: Record<ManualEquipmentStatus, string> = {
  AVAILABLE: 'Se puede incluir en rentas.',
  MAINTENANCE: 'Fuera de servicio por reparación; no se puede rentar.',
  INACTIVE: 'Retirada del inventario; no se puede rentar.',
};

/** Changes the manual state; Reserved and Rented are derived from confirmed rentals. */
export function EquipmentStatusControl({
  equipment,
  onChange,
}: {
  equipment: Equipment;
  onChange: (saved: Equipment) => void;
}) {
  const queryClient = useQueryClient();
  const manual = (manualEquipmentStatuses as string[]).includes(equipment.status)
    ? (equipment.status as ManualEquipmentStatus)
    : 'AVAILABLE';
  const mutation = useMutation({
    mutationFn: (status: ManualEquipmentStatus) => equipmentApi.updateStatus(equipment.id, status),
    onSuccess: async (saved) => {
      onChange(saved);
      queryClient.setQueryData(equipmentKeys.detail(saved.id), saved);
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: equipmentKeys.list }),
        queryClient.invalidateQueries({ queryKey: reportKeys.all }),
        queryClient.invalidateQueries({ queryKey: calendarKeys.all }),
      ]);
      notifications.show({
        title: 'Estado actualizado',
        message: `${saved.code} · ${equipmentStatuses[saved.status].label}`,
        color: 'green',
        icon: <IconCheck size={18} />,
      });
    },
    onError: (error) => {
      notifications.show({ title: 'No pudimos cambiar el estado', message: error.message, color: 'red' });
    },
  });
  const derived = equipment.displayStatus !== equipment.status;

  return (
    <Card withBorder padding="lg">
      <Stack gap="md">
        <Group justify="space-between">
          <Title order={2} size="h4">Estado</Title>
          <EquipmentStatusBadge status={equipment.displayStatus} />
        </Group>
        <SegmentedControl
          fullWidth
          value={manual}
          disabled={mutation.isPending}
          onChange={(value) => mutation.mutate(value as ManualEquipmentStatus)}
          data={manualEquipmentStatuses.map((value) => ({ value, label: equipmentStatuses[value].label }))}
          aria-label="Estado manual de la máquina"
        />
        <Text size="sm" c="dimmed">{descriptions[manual]}</Text>
        {derived ? (
          <Alert color="blue" icon={<IconInfoCircle size={18} />} title={`Se muestra como ${equipmentStatuses[equipment.displayStatus].label.toLowerCase()}`}>
            <Text size="sm" mb="xs">
              Reservada y Rentada se calculan a partir de las rentas confirmadas y del mantenimiento programado.
            </Text>
          </Alert>
        ) : null}
        {equipment.periods.length > 0 ? (
          <Stack gap={4}>
            <Text size="sm" fw={600}>Fechas</Text>
            <EquipmentPeriods periods={equipment.periods} />
          </Stack>
        ) : null}
      </Stack>
    </Card>
  );
}
