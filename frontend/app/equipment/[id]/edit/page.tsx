import type { Metadata } from 'next';

import { EquipmentEditor } from '@/features/equipment/equipment-editor';

export const metadata: Metadata = { title: 'Editar máquina | Inncosa Rentas' };

export default async function EditEquipmentPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  return <EquipmentEditor id={id} />;
}
