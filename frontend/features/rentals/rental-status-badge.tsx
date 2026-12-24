import { Badge } from '@mantine/core';
import { rentalStatuses, type RentalStatus } from './types';

/** Overdue is filled so it stands out from every other state. */
export function RentalStatusBadge({ status }: Readonly<{ status: RentalStatus }>) {
  const info = rentalStatuses[status];
  return <Badge color={info.color} variant={status === 'OVERDUE' ? 'filled' : 'light'}>{info.label}</Badge>;
}
