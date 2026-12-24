'use client';

import { Stack, Text } from '@mantine/core';
import { useEffect, useEffectEvent } from 'react';
import { PhotoFilePicker } from './photo-file-picker';
import type { PreparedPhoto } from './types';
import { usePhotoSelection } from './use-photo-selection';

export type DeliveryPhotoState = { prepared: PreparedPhoto | null; preparing: boolean };

/**
 * Delivery photo chosen while the rental is still being written. It is only held in the
 * page: the form uploads it to its machine once the rental is reserved.
 */
export function DeliveryPhotoField({ label, disabled = false, onChange }: {
  label: string;
  disabled?: boolean;
  onChange: (state: DeliveryPhotoState) => void;
}) {
  const selection = usePhotoSelection();
  const { prepared, preparing } = selection;
  const report = useEffectEvent((state: DeliveryPhotoState) => onChange(state));
  useEffect(() => { report({ prepared, preparing }); }, [prepared, preparing]);
  return <Stack gap={4}>
    <PhotoFilePicker label={label} selection={selection} disabled={disabled} />
    <Text size="xs" c="dimmed">Opcional. Se guarda con la máquina al reservar.</Text>
  </Stack>;
}
