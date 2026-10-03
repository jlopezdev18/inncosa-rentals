import { Badge } from '@mantine/core';
import { rentalStatuses, type RentalStatus } from './types';

export function RentalStatusBadge({ status }: { status: RentalStatus }) {
  const info = rentalStatuses[status];
  return <Badge color={info.color} variant="light">{info.label}</Badge>;
}
