import type { Metadata } from 'next';

import { UserDetail } from '@/features/users/user-detail';

export const metadata: Metadata = { title: 'Usuario | Inncosa Rentas' };

export default async function UserPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  return <UserDetail id={id} />;
}
