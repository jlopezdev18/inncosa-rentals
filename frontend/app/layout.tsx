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
import { Barlow, Barlow_Condensed } from 'next/font/google';

import { AppProviders } from '@/components/app-providers/app-providers';
import { ServiceWorkerRegistration } from '@/components/pwa/service-worker-registration';
import { AuthGate } from '@/features/auth/auth-gate';
import { brandColor } from '@/theme';

const barlow = Barlow({
  subsets: ['latin'], weight: ['400', '500', '600', '700'], variable: '--font-barlow', display: 'swap',
});
const barlowCondensed = Barlow_Condensed({
  subsets: ['latin'], weight: ['600', '700'], variable: '--font-barlow-condensed', display: 'swap',
});

export const metadata: Metadata = {
  title: 'Inncosa Rentas',
  description: 'Control de rentas de máquinas y equipos de Ferretería Inncosa.',
  icons: {
    icon: '/icons/icon-192.png',
    apple: '/icons/apple-touch-icon.png',
  },
  appleWebApp: { capable: true, title: 'Inncosa Rentas', statusBarStyle: 'default' },
};

export const viewport: Viewport = { themeColor: brandColor, viewportFit: 'cover' };

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="es" {...mantineHtmlProps} className={`${barlow.variable} ${barlowCondensed.variable}`}>
      <head>
        <ColorSchemeScript defaultColorScheme="light" />
      </head>
      <body>
        <ServiceWorkerRegistration />
        <AppProviders><AuthGate>{children}</AuthGate></AppProviders>
      </body>
    </html>
  );
}

