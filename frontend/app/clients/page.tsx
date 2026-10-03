import type { Metadata } from 'next';

import { ClientList } from '@/features/clients/client-list';

export const metadata: Metadata = { title: 'Clientes | Inncosa Rentas' };

export default function ClientsPage() {
  return <ClientList />;
}
