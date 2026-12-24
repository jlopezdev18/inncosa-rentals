import type { Metadata } from 'next';

import { UserList } from '@/features/users/user-list';

export const metadata: Metadata = { title: 'Usuarios | Inncosa Rentas' };

export default function UsersPage() {
  return <UserList />;
}
