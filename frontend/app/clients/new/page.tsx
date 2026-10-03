import type { Metadata } from 'next';

import { ClientForm } from '@/features/clients/client-form';

export const metadata: Metadata = { title: 'Nuevo cliente | Inncosa Rentas' };

export default function NewClientPage() {
  return <ClientForm />;
}
