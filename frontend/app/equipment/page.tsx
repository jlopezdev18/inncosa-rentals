import type { Metadata } from 'next';

import { EquipmentList } from '@/features/equipment/equipment-list';

export const metadata: Metadata = { title: 'Máquinas | Inncosa Rentas' };

export default function EquipmentPage() {
  return <EquipmentList />;
}
