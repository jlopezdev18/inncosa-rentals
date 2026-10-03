'use client';

import { Alert, Button, Card, Skeleton, Stack, Text } from '@mantine/core';
import { IconAlertCircle } from '@tabler/icons-react';
import Link from 'next/link';

import { ClientApiError } from './api';
import { ClientForm } from './client-form';
import { useClient } from './queries';

export function ClientEditor({ id }: { id: string }) {
  const query = useClient(id);
  if (query.isPending) {
    return <Card withBorder maw={860} mx="auto" role="status" aria-label="Cargando cliente"><Stack>
      <Text c="dimmed">Cargando cliente…</Text><Skeleton height={40} /><Skeleton height={120} /><Skeleton height={40} />
    </Stack></Card>;
  }
  if (query.isError) {
    const missing = query.error instanceof ClientApiError && query.error.status === 404;
    return <Stack maw={860} mx="auto">
      <Alert title={missing ? 'Cliente no encontrado' : 'No pudimos cargar el cliente'} color="red" icon={<IconAlertCircle size={18} />} role="alert">{query.error.message}</Alert>
      <Button component={Link} href="/clients" variant="default">Volver a clientes</Button>
      {!missing ? <Button onClick={() => void query.refetch()} loading={query.isFetching}>Reintentar</Button> : null}
    </Stack>;
  }
  return <ClientForm key={query.data.id} client={query.data} />;
}
