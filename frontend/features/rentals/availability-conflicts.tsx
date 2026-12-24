'use client';

import { Alert, Button, Group, Stack, Text } from '@mantine/core';
import { IconAlertTriangle } from '@tabler/icons-react';
import Link from 'next/link';
import { formatDate, type AvailabilityConflict } from './types';

function describe(conflict: AvailabilityConflict) {
  const until = conflict.endDate ? `al ${formatDate(conflict.endDate)}` : 'hasta que la devuelvan';
  return conflict.source === 'MAINTENANCE'
    ? `${conflict.equipmentCode} está en mantenimiento del ${formatDate(conflict.startDate)} ${until}.`
    : `${conflict.equipmentCode} ya está reservada o rentada del ${formatDate(conflict.startDate)} ${until}.`;
}

/** Explains why a machine cannot be reserved on the chosen dates, with links to see what occupies it. */
export function AvailabilityConflicts({ conflicts, title = 'Máquina ocupada en esas fechas' }: {
  conflicts: AvailabilityConflict[]; title?: string;
}) {
  if (!conflicts.length) return null;
  return <Alert color="orange" title={title} icon={<IconAlertTriangle size={18} />} role="alert">
    <Stack gap="xs">
      {conflicts.map(conflict => <Stack key={`${conflict.source}-${conflict.referenceId}-${conflict.equipmentId}`} gap={4}>
        <Text size="sm">{describe(conflict)}</Text>
        <Group gap="xs">
          {conflict.source === 'RENTAL' ? <Button component={Link} href={`/rentals/${encodeURIComponent(conflict.referenceId)}`}
            size="compact-xs" variant="light" color="orange">Ver renta</Button> : null}
          <Button component={Link} size="compact-xs" variant="subtle" color="orange"
            href={`/equipment/${encodeURIComponent(conflict.equipmentId)}/calendar?date=${encodeURIComponent(conflict.startDate)}`}>
            Ver calendario
          </Button>
        </Group>
      </Stack>)}
    </Stack>
  </Alert>;
}
