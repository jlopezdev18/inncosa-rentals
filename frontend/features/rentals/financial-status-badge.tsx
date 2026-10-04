import { Badge } from '@mantine/core';
import { financialStatuses, type FinancialStatus } from './types';

export function FinancialStatusBadge({ status }: { status: FinancialStatus }) {
  const { label, color } = financialStatuses[status];
  return <Badge color={color} variant="light">{label}</Badge>;
}
