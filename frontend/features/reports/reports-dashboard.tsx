'use client';

import { useState } from 'react';
import { Box, Stack, Tabs, Text, Title } from '@mantine/core';
import { ClientRentalsReport } from './client-rentals-report';
import { EquipmentReport } from './equipment-report';
import { FinancialReports } from './financial-reports';

/** 'balances' opens the finance tab on pending balances, the link the Hoy screen uses. */
export type ReportTab = 'equipment' | 'clients' | 'finance' | 'balances';

export function ReportsDashboard({ initialTab = 'equipment' }: Readonly<{ initialTab?: ReportTab }>) {
  const [tab, setTab] = useState<string | null>(initialTab === 'balances' ? 'finance' : initialTab);
  return <Stack gap="lg">
    <Box><Title order={1} size="h2">Reportes</Title>
      <Text c="dimmed">Consulta máquinas, rentas por cliente y dinero cobrado.</Text></Box>
    <Tabs value={tab} onChange={setTab} keepMounted={false}>
      <Tabs.List mb="lg">
        <Tabs.Tab value="equipment">Máquinas</Tabs.Tab>
        <Tabs.Tab value="clients">Rentas por cliente</Tabs.Tab>
        <Tabs.Tab value="finance">Finanzas</Tabs.Tab>
      </Tabs.List>
      <Tabs.Panel value="equipment">{tab === 'equipment' ? <EquipmentReport /> : null}</Tabs.Panel>
      <Tabs.Panel value="clients">{tab === 'clients' ? <ClientRentalsReport /> : null}</Tabs.Panel>
      <Tabs.Panel value="finance">{tab === 'finance' ? <FinancialReports initialCategory={initialTab === 'balances' ? 'BALANCES' : 'PAYMENTS'} /> : null}</Tabs.Panel>
    </Tabs>
  </Stack>;
}
