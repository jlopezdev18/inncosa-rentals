import type { Metadata } from 'next';

import { ForgotPasswordView } from '@/features/auth/forgot-password-view';

export const metadata: Metadata = { title: 'Recuperar contraseña | Inncosa Rentas' };

export default function ForgotPasswordPage() {
  return <ForgotPasswordView />;
}
