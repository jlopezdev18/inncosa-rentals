import { Badge } from '@mantine/core';

import { equipmentStatuses, type EquipmentStatus } from './types';

export function EquipmentStatusBadge({ status }: { status: EquipmentStatus }) {
  const { label, color } = equipmentStatuses[status];
  return <Badge variant="dot" color={color} size="md" tt="none">{label}</Badge>;
}
