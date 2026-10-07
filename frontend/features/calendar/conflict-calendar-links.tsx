'use client';
import { Button, Stack } from '@mantine/core';
import Link from 'next/link';
import { RentalApiError } from '@/features/rentals/api';

export function ConflictCalendarLinks({ error }: { error: Error }) {
  if (!(error instanceof RentalApiError) || !error.conflicts.length) return null;
  return <Stack gap="xs" mt="sm">{error.conflicts.map((conflict, index) => <Button key={index} component={Link} size="xs" variant="light"
    href={`/equipment/${encodeURIComponent(conflict.equipmentId)}/calendar?date=${encodeURIComponent(conflict.startDate)}`}>
    Ver calendario de {conflict.equipmentCode}
  </Button>)}</Stack>;
}
