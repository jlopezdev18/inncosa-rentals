import { Badge, Group, Stack, Text } from '@mantine/core';

import { equipmentStatuses, formatDateRange, type EquipmentPeriod } from './types';

/** Lists the current and upcoming reserved, rented and maintenance dates of a machine. */
export function EquipmentPeriods({ periods }: { periods: EquipmentPeriod[] }) {
  if (periods.length === 0) return <Text size="sm" c="dimmed">—</Text>;
  return (
    <Stack gap={4}>
      {periods.map((period) => {
        const { label, color } = equipmentStatuses[period.kind];
        return (
          <Group key={`${period.kind}-${period.startDate}-${period.rentalId ?? ''}`} gap={6} wrap="nowrap">
            <Badge size="xs" variant="light" color={color} miw={92}>{label}</Badge>
            <Text size="sm" style={{ whiteSpace: 'nowrap' }}>{formatDateRange(period.startDate, period.endDate)}</Text>
            {period.clientName ? <Text size="xs" c="dimmed" lineClamp={1}>{period.clientName}</Text> : null}
          </Group>
        );
      })}
    </Stack>
  );
}
