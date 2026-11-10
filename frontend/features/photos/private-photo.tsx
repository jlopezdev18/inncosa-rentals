'use client';

import { Alert, Button, Image, Skeleton, Stack } from '@mantine/core';
import { useQuery } from '@tanstack/react-query';
import { useRef, useState } from 'react';
import { photosApi } from './api';

export function PrivatePhoto({ photoId, alt }: { photoId: string; alt: string }) {
  const retried = useRef(false);
  const [failed, setFailed] = useState(false);
  const [attempt, setAttempt] = useState(0);
  const query = useQuery({
    queryKey: ['photos', 'read-url', photoId],
    queryFn: ({ signal }) => photosApi.readUrl(photoId, signal),
    staleTime: 240_000,
    refetchInterval: 240_000,
    gcTime: 0,
    retry: false,
  });

  async function reload() {
    const result = await query.refetch();
    setFailed(result.isError);
    setAttempt((value) => value + 1);
  }

  function imageFailed() {
    if (retried.current) { setFailed(true); return; }
    retried.current = true;
    void reload();
  }

  if (query.isPending) return <Skeleton height={180} role="status" aria-label="Cargando fotografía" />;
  if (query.isError || failed) return <Alert color="red" title="No pudimos mostrar la fotografía" role="alert">
    <Stack gap="xs">
      {query.error?.message ?? 'La visualización venció o el archivo no está disponible.'}
      <Button size="xs" variant="light" onClick={() => { retried.current = false; void reload(); }} loading={query.isFetching}>Reintentar fotografía</Button>
    </Stack>
  </Alert>;
  return <Image key={attempt} src={query.data.url} alt={alt} mah={240} fit="contain" radius="sm"
    referrerPolicy="no-referrer" onError={imageFailed} />;
}
