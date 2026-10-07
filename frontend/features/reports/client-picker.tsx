'use client';

import { Alert, Button, Select, Stack, Text } from '@mantine/core';
import { useClientList } from '@/features/clients/queries';

export function ReportClientPicker({ value, onChange, required = false }: {
  value: string | null; onChange: (clientId: string | null) => void; required?: boolean;
}) {
  const clients = useClientList('');
  return <Stack gap="xs">
    <Select label="Cliente" withAsterisk={required} searchable clearable value={value} onChange={onChange}
      placeholder={clients.isPending ? 'Cargando clientes…' : required ? 'Selecciona un cliente' : 'Todos los clientes'}
      disabled={clients.isPending || clients.isError} nothingFoundMessage="No se encontraron clientes"
      data={(clients.data ?? []).map(client => ({ value: client.id, label: `${client.name} · ${client.identityNumber}` }))} />
    {clients.isError ? <Alert color="red" role="alert"><Stack gap="xs"><Text size="sm">{clients.error.message}</Text>
      <Button size="xs" onClick={() => void clients.refetch()} loading={clients.isFetching}>Reintentar clientes</Button>
    </Stack></Alert> : null}
  </Stack>;
}
