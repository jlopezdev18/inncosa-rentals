import { Anchor, Group, Stack, Text } from '@mantine/core';
import Link from 'next/link';
import { RentalStatusBadge } from '@/features/rentals/rental-status-badge';
import { formatMoney, formatTimestamp } from '@/features/rentals/types';
import type { ReportColumn } from './report-results';
import type { RentalReportRecord, RentalSummary } from './types';

export function RentalReportLink({ id }: { id: string }) {
  return <Anchor component={Link} href={`/rentals/${id}`} aria-label={`Ver renta ${id}`}>
    {id.slice(0, 8).toUpperCase()}
  </Anchor>;
}

export const rentalReportColumns: ReportColumn<RentalReportRecord>[] = [
  { label: 'Renta', render: row => <RentalReportLink id={row.rentalId} /> },
  { label: 'Cliente', render: row => <Text size="sm">{row.clientName}</Text> },
  { label: 'Estado', render: row => <RentalStatusBadge status={row.status} /> },
  { label: 'Creación', render: row => <Text size="sm">{formatTimestamp(row.createdAt)}</Text> },
  { label: 'Máquinas', render: row => <Text size="sm">{row.machineCount}</Text> },
  { label: 'Total acordado', render: row => <Text size="sm">{formatMoney(row.grandTotal)}</Text> },
  { label: 'Pagado', render: row => <Text size="sm">{formatMoney(row.totalPaid)}</Text> },
  { label: 'Saldo', render: row => <Text size="sm" fw={600}>{formatMoney(row.pendingBalance)}</Text> },
];

export function RentalReportSummary({ value }: { value: RentalSummary }) {
  return <Group gap="xl">
    <Stack gap={2}><Text size="sm" c="dimmed">Total acordado</Text><Text fw={700}>{formatMoney(value.grandTotal)}</Text></Stack>
    <Stack gap={2}><Text size="sm" c="dimmed">Pagado</Text><Text fw={700}>{formatMoney(value.totalPaid)}</Text></Stack>
    <Stack gap={2}><Text size="sm" c="dimmed">Saldo pendiente</Text><Text fw={700}>{formatMoney(value.pendingBalance)}</Text></Stack>
  </Group>;
}
