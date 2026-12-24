'use client';

import { useState } from 'react';
import { Card, Group, Select, SimpleGrid, Stack, Text, TextInput } from '@mantine/core';
import { formatDate, formatMoney, paymentMethods, todayInHonduras } from '@/features/rentals/types';
import { ReportClientPicker } from './client-picker';
import { useBalancesReport, useIncomeReport, usePaymentsReport } from './queries';
import { ReportResults, type ReportColumn } from './report-results';
import { rentalReportColumns, RentalReportLink, RentalReportSummary } from './rental-report-details';
import type { DateFilter, IncomeReportRecord, PaymentReportRecord } from './types';

export type FinanceCategory = 'PAYMENTS' | 'BALANCES' | 'INCOME';
const categories: { value: FinanceCategory; label: string }[] = [
  { value: 'PAYMENTS', label: 'Pagos recibidos' }, { value: 'BALANCES', label: 'Saldos pendientes' },
  { value: 'INCOME', label: 'Ingresos por rango' },
];
const paymentColumns: ReportColumn<PaymentReportRecord>[] = [
  { label: 'Fecha', render: row => <Text size="sm">{formatDate(row.paymentDate)}</Text> },
  { label: 'Cliente', render: row => <Text size="sm">{row.clientName}</Text> },
  { label: 'Renta', render: row => <RentalReportLink id={row.rentalId} /> },
  { label: 'Método', render: row => <Text size="sm">{paymentMethods[row.paymentMethod]}</Text> },
  { label: 'Referencia del pago', render: row => <Text size="sm" style={{ overflowWrap: 'anywhere' }}>{row.reference ?? '—'}</Text> },
  { label: 'Importe', render: row => <Text size="sm" fw={600}>{formatMoney(row.amount)}</Text> },
];
const incomeColumns: ReportColumn<IncomeReportRecord>[] = [
  { label: 'Día', render: row => <Text size="sm">{formatDate(row.date)}</Text> },
  { label: 'Pagos recibidos', render: row => <Text size="sm">{row.paymentCount}</Text> },
  { label: 'Ingresos', render: row => <Text size="sm" fw={600}>{formatMoney(row.amount)}</Text> },
];

function PaymentsReport({ filters, enabled, onPageChange }: {
  filters: DateFilter; enabled: boolean; onPageChange: (page: number) => void;
}) {
  const query = usePaymentsReport(filters, enabled);
  return <ReportResults query={query} enabled={enabled} columns={paymentColumns} recordKey={row => row.paymentId}
    summary={value => <Text fw={700}>Total recibido: {formatMoney(value.receivedTotal)}</Text>} onPageChange={onPageChange} />;
}
function IncomeReport({ filters, enabled, onPageChange }: {
  filters: DateFilter; enabled: boolean; onPageChange: (page: number) => void;
}) {
  const query = useIncomeReport(filters, enabled);
  return <ReportResults query={query} enabled={enabled} columns={incomeColumns} recordKey={row => row.date}
    summary={value => <Group gap="xl"><Text fw={700}>Total recibido: {formatMoney(value.receivedTotal)}</Text>
      <Text size="sm">{value.paymentCount} pagos recibidos</Text></Group>} onPageChange={onPageChange} />;
}
function BalancesReport({ clientId, page, onPageChange }: {
  clientId?: string; page: number; onPageChange: (page: number) => void;
}) {
  const query = useBalancesReport({ clientId, page, size: 20 });
  return <ReportResults query={query} columns={rentalReportColumns} recordKey={row => row.rentalId}
    summary={value => <RentalReportSummary value={value} />} onPageChange={onPageChange} />;
}

export function FinancialReports({ initialCategory = 'PAYMENTS' }: Readonly<{ initialCategory?: FinanceCategory }>) {
  const [category, setCategory] = useState<FinanceCategory>(initialCategory);
  const [clientId, setClientId] = useState<string | null>(null);
  const [dates, setDates] = useState(() => { const today = todayInHonduras(); return { from: `${today.slice(0, 7)}-01`, to: today }; });
  const [page, setPage] = useState(0);
  const validDates = Boolean(dates.from && dates.to && dates.from <= dates.to);
  const filters = { ...dates, clientId: clientId ?? undefined, page, size: 20 };
  return <Stack>
    <Card withBorder><Stack>
      <SimpleGrid cols={{ base: 1, sm: 2 }}>
        <Select label="Reporte financiero" allowDeselect={false} data={categories} value={category}
          onChange={value => { if (value) { setCategory(value as FinanceCategory); setPage(0); } }} />
        <ReportClientPicker value={clientId} onChange={value => { setClientId(value); setPage(0); }} />
      </SimpleGrid>
      {category !== 'BALANCES' ? <SimpleGrid cols={{ base: 1, sm: 2 }}>
        <TextInput type="date" label="Desde" withAsterisk value={dates.from} max={dates.to || undefined}
          error={!dates.from ? 'Selecciona una fecha.' : undefined}
          onChange={event => { setDates({ ...dates, from: event.currentTarget.value }); setPage(0); }} />
        <TextInput type="date" label="Hasta" withAsterisk value={dates.to} min={dates.from || undefined}
          error={!dates.to ? 'Selecciona una fecha.' : dates.to < dates.from ? 'La fecha final no puede ser anterior al inicio.' : undefined}
          onChange={event => { setDates({ ...dates, to: event.currentTarget.value }); setPage(0); }} />
      </SimpleGrid> : null}
      <Text size="sm" c="dimmed">{category === 'BALANCES'
        ? 'Deuda actual de rentas reservadas, activas, atrasadas o devueltas. Excluye borradores y canceladas.'
        : 'Dinero cobrado por fecha del pago, incluyendo anticipos en borradores. Excluye crédito y pagos anulados. Las fechas son inclusivas.'}</Text>
    </Stack></Card>
    {category === 'PAYMENTS' ? <PaymentsReport filters={filters} enabled={validDates} onPageChange={setPage} />
      : category === 'INCOME' ? <IncomeReport filters={filters} enabled={validDates} onPageChange={setPage} />
        : <BalancesReport clientId={clientId ?? undefined} page={page} onPageChange={setPage} />}
  </Stack>;
}
