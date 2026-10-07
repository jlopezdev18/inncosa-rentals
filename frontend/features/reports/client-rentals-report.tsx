'use client';

import { useState } from 'react';
import { Card, Stack, Text } from '@mantine/core';
import { ReportClientPicker } from './client-picker';
import { useClientRentalsReport } from './queries';
import { ReportResults } from './report-results';
import { rentalReportColumns, RentalReportSummary } from './rental-report-details';

export function ClientRentalsReport() {
  const [clientId, setClientId] = useState<string | null>(null);
  const [page, setPage] = useState(0);
  const query = useClientRentalsReport({ clientId: clientId ?? '', page, size: 20 });
  return <Stack>
    <Card withBorder><Stack>
      <ReportClientPicker value={clientId} required onChange={value => { setClientId(value); setPage(0); }} />
      <Text size="sm" c="dimmed">Incluye borradores y canceladas, identificados por su estado.</Text>
    </Stack></Card>
    <ReportResults query={query} enabled={Boolean(clientId)} prompt="Selecciona un cliente para consultar sus rentas."
      columns={rentalReportColumns} recordKey={row => row.rentalId}
      summary={value => <RentalReportSummary value={value} />} onPageChange={setPage} />
  </Stack>;
}
