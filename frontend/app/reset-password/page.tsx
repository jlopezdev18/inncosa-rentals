import type { Metadata } from 'next';
import { Suspense } from 'react';

import { ResetPasswordView } from '@/features/auth/reset-password-view';

export const metadata: Metadata = { title: 'Nueva contraseña | Inncosa Rentas', referrer: 'no-referrer' };

export default function ResetPasswordPage() {
  return <Suspense><ResetPasswordView /></Suspense>;
}
