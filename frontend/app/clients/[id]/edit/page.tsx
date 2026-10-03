import type { Metadata } from 'next';

import { ClientEditor } from '@/features/clients/client-editor';

export const metadata: Metadata = { title: 'Editar cliente | Inncosa Rentas' };

export default async function EditClientPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  return <ClientEditor id={id} />;
}
