'use client';

import { Alert, Button, Group, SimpleGrid, Stack, Text, Title } from '@mantine/core';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { formatTimestamp, type RentalStatus } from '@/features/rentals/types';
import { photosApi } from './api';
import { PhotoFilePicker } from './photo-file-picker';
import { PrivatePhoto } from './private-photo';
import type { PhotoTarget } from './types';
import { usePhotoSelection } from './use-photo-selection';

type EvidenceContext = { rentalId: string; rentalItemId: string };
type EvidenceTarget = Extract<PhotoTarget, { kind: 'rentalItem' }>;

function EvidenceUpload({ target, onSaved }: { target: EvidenceTarget; onSaved: () => Promise<void> }) {
  const selection = usePhotoSelection();
  const label = target.photoType === 'DELIVERY' ? 'entrega' : 'devolución';
  const mutation = useMutation({
    mutationFn: () => {
      if (!selection.prepared) throw new Error('Selecciona una fotografía antes de subir.');
      return photosApi.upload(target, selection.prepared);
    },
    onSuccess: async () => { await selection.select(null); await onSaved(); },
  });
  const pickerSelection = { ...selection, select: async (file: File | null) => {
    mutation.reset();
    await selection.select(file);
  } };
  return <Stack gap="sm">
    <PhotoFilePicker label={`Agregar fotografía de ${label}`} selection={pickerSelection} disabled={mutation.isPending} />
    {mutation.isError ? <Alert color="red" title="No se confirmó la fotografía" role="alert">{mutation.error.message}</Alert> : null}
    {mutation.isSuccess && !selection.file ? <Text c="green" size="sm" role="status">Fotografía guardada.</Text> : null}
    <Group justify="flex-end"><Button size="sm" onClick={() => mutation.mutate()} loading={mutation.isPending}
      disabled={!selection.prepared || selection.preparing}>Guardar fotografía de {label}</Button></Group>
  </Stack>;
}

export function RentalItemPhotos({ context, status }: { context: EvidenceContext; status: RentalStatus }) {
  const target: EvidenceTarget = { kind: 'rentalItem', ...context, photoType: 'DELIVERY' };
  const queryClient = useQueryClient();
  const key = ['photos', 'rentalItem', context.rentalId, context.rentalItemId];
  const confirmed = status !== 'DRAFT' && status !== 'CANCELLED';
  const query = useQuery({ queryKey: key, queryFn: ({ signal }) => photosApi.list(target, signal), retry: false, enabled: status !== 'DRAFT' });
  if (status === 'DRAFT') return <Text size="sm" c="dimmed">Reserva la renta para agregar fotos de entrega y devolución de esta máquina.</Text>;
  return <Stack gap="md">
    <Title order={3} size="h5">Fotografías de esta máquina</Title>
    {query.isPending ? <Text size="sm" role="status">Cargando fotografías…</Text> : null}
    {query.isError ? <Alert color="red" title="No pudimos cargar las fotografías" role="alert"><Stack gap="xs">
      <Text size="sm">{query.error.message}</Text>
      <Button size="xs" variant="light" onClick={() => void query.refetch()} loading={query.isFetching}>Reintentar</Button>
    </Stack></Alert> : null}
    <SimpleGrid cols={{ base: 1, sm: 2 }}>
      {(['DELIVERY', 'RETURN'] as const).map((photoType) => {
        const label = photoType === 'DELIVERY' ? 'Entrega' : 'Devolución';
        const photos = (query.data ?? []).filter((photo) => photo.photoType === photoType);
        return <Stack key={photoType} gap="sm">
          <Text fw={600}>{label}</Text>
          {photos.map((photo) => <Stack key={photo.id} gap="xs">
            <PrivatePhoto photoId={photo.id} alt={`Evidencia de ${label.toLocaleLowerCase('es')}`} />
            <Text size="xs" c="dimmed">{formatTimestamp(photo.createdAt)} · {photo.createdBy}</Text>
          </Stack>)}
          {query.data && !photos.length ? <Text size="sm" c="dimmed">Todavía no hay fotografías.</Text> : null}
          {confirmed ? <EvidenceUpload target={{ ...target, photoType }} onSaved={async () => {
            await queryClient.invalidateQueries({ queryKey: key });
          }} /> : null}
        </Stack>;
      })}
    </SimpleGrid>
  </Stack>;
}
