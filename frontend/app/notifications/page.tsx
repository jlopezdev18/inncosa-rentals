import type { Metadata } from 'next';

import { NotificationsView } from '@/features/notifications/notifications-view';

export const metadata: Metadata = { title: 'Notificaciones | Inncosa Rentas' };

export default function NotificationsPage() {
  return <NotificationsView />;
}
