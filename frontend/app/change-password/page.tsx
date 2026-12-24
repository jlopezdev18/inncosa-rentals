import type { Metadata } from 'next';

import { ChangePasswordView } from '@/features/auth/change-password-view';

export const metadata: Metadata = { title: 'Cambiar contraseña | Inncosa Rentas' };

export default function ChangePasswordPage() {
  return <ChangePasswordView />;
}
