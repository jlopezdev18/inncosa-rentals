'use client';

import { Alert, Button, Card, Skeleton, Stack, Text } from '@mantine/core';
import { IconAlertCircle } from '@tabler/icons-react';
import Link from 'next/link';

import { EquipmentApiError } from './api';
import { EquipmentForm } from './equipment-form';
import { useEquipment } from './queries';

export function EquipmentEditor({ id }: { id: string }) {
  const query = useEquipment(id);

  if (query.isPending) {
    return <Card withBorder maw={860} mx="auto" role="status" aria-label="Cargando máquina"><Stack>
      <Text c="dimmed">Cargando máquina…</Text><Skeleton height={40} /><Skeleton height={120} /><Skeleton height={40} />
    </Stack></Card>;
  }

  if (query.isError) {
    const missing = query.error instanceof EquipmentApiError && query.error.status === 404;
    return <Stack maw={860} mx="auto">
      <Alert title={missing ? 'Máquina no encontrada' : 'No pudimos cargar la máquina'} color="red" icon={<IconAlertCircle size={18} />} role="alert">{query.error.message}</Alert>
      <Button component={Link} href="/equipment" variant="default">Volver a máquinas</Button>
      {!missing ? <Button onClick={() => void query.refetch()} loading={query.isFetching}>Reintentar</Button> : null}
    </Stack>;
  }

  return <EquipmentForm key={query.data.id} equipment={query.data} />;
}
