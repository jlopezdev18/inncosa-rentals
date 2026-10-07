import '@mantine/core/styles.css';
import '@mantine/dates/styles.css';
import '@mantine/dropzone/styles.css';
import '@mantine/notifications/styles.css';
import '@fullcalendar/react/skeleton.css';
import '@fullcalendar/react/themes/classic/theme.css';
import '@fullcalendar/react/themes/classic/palette.css';
import './globals.css';

import { ColorSchemeScript, mantineHtmlProps } from '@mantine/core';
import type { Metadata, Viewport } from 'next';

import { AppProviders } from '@/components/app-providers/app-providers';
import { OperatingShell } from '@/components/operating-shell/operating-shell';
import { ServiceWorkerRegistration } from '@/components/pwa/service-worker-registration';
import { brandColor } from '@/theme';

export const metadata: Metadata = {
  title: 'Inncosa Rentas',
  description: 'Control de rentas de máquinas y equipos de Ferretería Inncosa.',
  icons: {
    icon: '/icons/icon-192.png',
    apple: '/icons/apple-touch-icon.png',
  },
  appleWebApp: { capable: true, title: 'Inncosa Rentas', statusBarStyle: 'default' },
};

export const viewport: Viewport = { themeColor: brandColor };

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="es" {...mantineHtmlProps}>
      <head>
        <ColorSchemeScript defaultColorScheme="light" />
      </head>
      <body>
        <ServiceWorkerRegistration />
        <AppProviders><OperatingShell>{children}</OperatingShell></AppProviders>
      </body>
    </html>
  );
}

