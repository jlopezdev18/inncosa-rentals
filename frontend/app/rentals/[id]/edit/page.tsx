import type { Metadata } from 'next';
import { RentalDetail } from '@/features/rentals/rental-detail';

export const metadata: Metadata = { title: 'Editar renta | Inncosa Rentas' };
export default async function EditRentalPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  return <RentalDetail id={id} editing />;
}
