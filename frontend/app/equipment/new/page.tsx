import type { Metadata } from 'next';

import { EquipmentForm } from '@/features/equipment/equipment-form';

export const metadata: Metadata = { title: 'Nueva máquina | Inncosa Rentas' };

export default function NewEquipmentPage() {
  return <EquipmentForm />;
}
