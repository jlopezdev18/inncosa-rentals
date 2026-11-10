'use client';

import { Alert, Button, Skeleton, Stack, Text } from '@mantine/core';
import { useQuery } from '@tanstack/react-query';
import { photosApi } from './api';
import { PrivatePhoto } from './private-photo';

export const equipmentPhotoKey = (id: string) => ['photos', 'equipment', id] as const;

export function EquipmentMainPhoto({ equipmentId }: { equipmentId: string }) {
  const query = useQuery({
    queryKey: equipmentPhotoKey(equipmentId),
    queryFn: ({ signal }) => photosApi.list({ kind: 'equipment', equipmentId }, signal),
    retry: false,
  });
  if (query.isPending) return <Skeleton height={160} role="status" aria-label="Cargando foto principal" />;
  if (query.isError) return <Alert color="red" title="No pudimos consultar la foto principal" role="alert">
    <Stack gap="xs"><Text size="sm">{query.error.message}</Text>
      <Button size="xs" variant="light" onClick={() => void query.refetch()} loading={query.isFetching}>Reintentar</Button>
    </Stack>
  </Alert>;
  const photo = query.data[0];
  return photo ? <Stack gap="xs"><Text size="sm" fw={500}>Foto principal vigente</Text>
    <PrivatePhoto key={photo.id} photoId={photo.id} alt="Foto principal de la máquina" /></Stack>
    : <Text size="sm" c="dimmed">Esta máquina todavía no tiene foto principal.</Text>;
}
