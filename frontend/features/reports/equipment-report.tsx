'use client';

import { useState } from 'react';
import { Anchor, Card, Group, NumberInput, Select, SimpleGrid, Stack, Text } from '@mantine/core';
import Link from 'next/link';
import { useAuth } from '@/features/auth/auth-context';
import { EquipmentCode } from '@/features/equipment/equipment-code';
import { EquipmentStatusBadge } from '@/features/equipment/equipment-status-badge';
import { RentalStatusBadge } from '@/features/rentals/rental-status-badge';
import { formatDate } from '@/features/rentals/types';
import { useEquipmentReport } from './queries';
import { ReportResults, type ReportColumn } from './report-results';
import { RentalReportLink } from './rental-report-details';
import type { EquipmentCategory, EquipmentReportRecord } from './types';

const categories: { value: EquipmentCategory; label: string }[] = [
  { value: 'AVAILABLE', label: 'Máquinas disponibles' }, { value: 'RENTED', label: 'Máquinas rentadas' },
  { value: 'OVERDUE', label: 'Máquinas atrasadas' }, { value: 'EXPIRING', label: 'Próximas a vencer' },
];
function MachineCell({ row }: { row: EquipmentReportRecord }) {
  const { can } = useAuth();
  return <Stack gap={4} align="flex-start">
    {can('EQUIPMENT_EDIT') ? (
      <Anchor component={Link} href={`/equipment/${row.equipmentId}/edit`} aria-label={`Editar ${row.equipmentCode}`}><EquipmentCode code={row.equipmentCode} /></Anchor>
    ) : <EquipmentCode code={row.equipmentCode} />}
    <Text size="sm">{row.equipmentName}</Text>
  </Stack>;
}
const machineColumn: ReportColumn<EquipmentReportRecord> = { label: 'Máquina', render: row => <MachineCell row={row} /> };
const availableColumns: ReportColumn<EquipmentReportRecord>[] = [machineColumn,
  { label: 'Estado de la máquina', render: row => <EquipmentStatusBadge status={row.equipmentStatus} /> },
];
const rentedColumns: ReportColumn<EquipmentReportRecord>[] = [machineColumn,
  { label: 'Cliente', render: row => <Text size="sm">{row.clientName ?? '—'}</Text> },
  { label: 'Renta', render: row => row.rentalId ? <RentalReportLink id={row.rentalId} /> : '—' },
  { label: 'Estado del item', render: row => row.status ? <RentalStatusBadge status={row.status} /> : '—' },
  { label: 'Inicio', render: row => <Text size="sm">{row.startDate ? formatDate(row.startDate) : '—'}</Text> },
  { label: 'Devolución esperada', render: row => <Text size="sm">{row.expectedReturnDate ? formatDate(row.expectedReturnDate) : '—'}</Text> },
];

export function EquipmentReport() {
  const [category, setCategory] = useState<EquipmentCategory>('AVAILABLE');
  const [days, setDays] = useState<number | string>(3);
  const [page, setPage] = useState(0);
  const validDays = typeof days === 'number' && Number.isInteger(days) && days >= 0 && days <= 365;
  const enabled = category !== 'EXPIRING' || validDays;
  const query = useEquipmentReport({ category, days: category === 'EXPIRING' && validDays ? days : undefined, page, size: 20 }, enabled);
  return <Stack>
    <Card withBorder><Stack><SimpleGrid cols={{ base: 1, sm: 2 }}>
      <Select label="Reporte de máquinas" allowDeselect={false} value={category} data={categories}
        onChange={value => { if (value) { setCategory(value as EquipmentCategory); setPage(0); } }} />
      {category === 'EXPIRING' ? <NumberInput label="Días próximos" value={days} min={0} max={365}
        allowDecimal={false} allowNegative={false} error={!validDays ? 'Ingresa un entero entre 0 y 365.' : undefined}
        onChange={value => { setDays(value); setPage(0); }} description="Desde hoy, incluyendo ambas fechas." /> : null}
    </SimpleGrid><Text size="sm" c="dimmed">
      {category === 'AVAILABLE' ? 'Disponibilidad para hoy. Una reserva futura no bloquea la máquina.'
        : category === 'OVERDUE' ? 'Incluye devoluciones esperadas anteriores a hoy y los items marcados como atrasados.'
          : category === 'EXPIRING' ? 'Items activos cuya devolución esperada está dentro de la ventana seleccionada.'
            : 'Items activos o atrasados ya iniciados y sin devolución registrada.'}
    </Text></Stack></Card>
    <ReportResults query={query} enabled={enabled} columns={category === 'AVAILABLE' ? availableColumns : rentedColumns}
      recordKey={row => row.rentalItemId ?? row.equipmentId} onPageChange={setPage}
      summary={value => <Group gap="xl"><Text fw={700}>{value.machineCount} máquinas distintas</Text>
        <Text size="sm" c="dimmed">Fecha del reporte: {formatDate(value.asOf)}</Text></Group>} />
  </Stack>;
}
