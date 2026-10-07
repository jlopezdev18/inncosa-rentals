'use client';

import type { ReactNode } from 'react';
import { Alert, Button, Card, Group, Pagination, SimpleGrid, Skeleton, Stack, Table, Text } from '@mantine/core';
import { IconRefresh } from '@tabler/icons-react';
import type { UseQueryResult } from '@tanstack/react-query';
import type { ReportPage } from './types';

export type ReportColumn<T> = { label: string; render: (record: T) => ReactNode };

export function ReportResults<T, S>({ query, enabled = true, prompt, columns, recordKey, summary, onPageChange }: {
  query: UseQueryResult<ReportPage<T, S>, Error>; enabled?: boolean; prompt?: string;
  columns: ReportColumn<T>[]; recordKey: (record: T) => string;
  summary: (value: S) => ReactNode; onPageChange: (page: number) => void;
}) {
  return <Stack gap="md">
    <Group justify="space-between">
      <Text size="sm" c="dimmed" role="status">
        {enabled && query.isSuccess ? `${query.data.total} registros · Los totales incluyen todos los resultados filtrados.` : 'Resultados del reporte'}
      </Text>
      <Button variant="light" leftSection={<IconRefresh size={16} />} disabled={!enabled}
        loading={enabled && query.isFetching} onClick={() => void query.refetch()}>Actualizar</Button>
    </Group>
    {!enabled ? <Card withBorder><Text c="dimmed">{prompt ?? 'Completa los filtros para consultar.'}</Text></Card>
      : query.isPending ? <Card withBorder role="status" aria-label="Cargando reporte"><Stack>
        <Text c="dimmed">Cargando reporte…</Text><Skeleton height={40} /><Skeleton height={120} />
      </Stack></Card>
      : query.isError ? <Alert color="red" title="No pudimos cargar el reporte" role="alert"><Stack>
        <Text size="sm">{query.error.message}</Text>
        <Button onClick={() => void query.refetch()} loading={query.isFetching}>Reintentar</Button>
      </Stack></Alert> : <>
        <Card withBorder padding="lg">{summary(query.data.summary)}</Card>
        {query.data.records.length === 0 ? <Card withBorder padding="xl"><Stack align="center">
          <Text ta="center" c="dimmed">No hay resultados para estos filtros.</Text>
          {query.data.page > 0 ? <Button variant="light" onClick={() => onPageChange(0)}>Volver a la primera página</Button> : null}
        </Stack></Card> : <>
          <Card withBorder visibleFrom="sm"><Table.ScrollContainer minWidth={750}>
            <Table verticalSpacing="md"><Table.Thead><Table.Tr>
              {columns.map(column => <Table.Th key={column.label}>{column.label}</Table.Th>)}
            </Table.Tr></Table.Thead><Table.Tbody>
              {query.data.records.map(record => <Table.Tr key={recordKey(record)}>
                {columns.map(column => <Table.Td key={column.label}>{column.render(record)}</Table.Td>)}
              </Table.Tr>)}
            </Table.Tbody></Table>
          </Table.ScrollContainer></Card>
          <SimpleGrid cols={1} hiddenFrom="sm">{query.data.records.map(record =>
            <Card withBorder padding="lg" key={recordKey(record)}><Stack gap="sm">
              {columns.map(column => <Stack gap={2} key={column.label}>
                <Text size="xs" fw={600} c="dimmed">{column.label}</Text>{column.render(record)}
              </Stack>)}
            </Stack></Card>)}
          </SimpleGrid>
        </>}
        {query.data.total > query.data.size ? <Group justify="center">
          <Pagination total={Math.ceil(query.data.total / query.data.size)} value={query.data.page + 1}
            onChange={value => onPageChange(value - 1)} size="sm" siblings={0}
            getItemProps={page => ({ 'aria-label': `Página ${page}` })} />
        </Group> : null}
      </>}
  </Stack>;
}
