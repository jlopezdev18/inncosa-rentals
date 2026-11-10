'use client';

import { FileInput, Image, Stack, Text } from '@mantine/core';
import { useEffect, useRef } from 'react';
import type { usePhotoSelection } from './use-photo-selection';

function PhotoPreview({ blob }: { blob: Blob }) {
  const image = useRef<HTMLImageElement>(null);
  useEffect(() => {
    const url = URL.createObjectURL(blob);
    if (image.current) image.current.src = url;
    return () => URL.revokeObjectURL(url);
  }, [blob]);
  return <Image ref={image} alt="Vista previa de la fotografía seleccionada" mah={220} fit="contain" radius="sm" />;
}

export function PhotoFilePicker({ selection, label, disabled = false }: {
  selection: ReturnType<typeof usePhotoSelection>;
  label: string;
  disabled?: boolean;
}) {
  return <Stack gap="xs">
    <FileInput label={label} description="JPEG, PNG o WebP, hasta 10 MB. Se optimizará antes de subir."
      placeholder="Seleccionar fotografía" accept="image/jpeg,image/png,image/webp" clearable
      value={selection.file} onChange={(file) => void selection.select(file)}
      error={selection.error} disabled={disabled || selection.preparing} />
    {selection.preparing ? <Text size="sm" role="status">Preparando fotografía…</Text> : null}
    {selection.prepared ? <>
      <PhotoPreview blob={selection.prepared.blob} />
      <Text size="xs" c="dimmed">Lista para subir · {Math.ceil(selection.prepared.blob.size / 1024)} KB</Text>
    </> : null}
  </Stack>;
}
