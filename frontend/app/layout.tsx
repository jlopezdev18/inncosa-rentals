import '@mantine/core/styles.css';
import '@mantine/dates/styles.css';
import '@mantine/dropzone/styles.css';
import '@mantine/notifications/styles.css';
import '@fullcalendar/react/skeleton.css';
import '@fullcalendar/react/themes/classic/theme.css';
import '@fullcalendar/react/themes/classic/palette.css';
import './globals.css';

import { ColorSchemeScript, mantineHtmlProps } from '@mantine/core';
import type { Metadata } from 'next';

import { AppProviders } from '@/components/app-providers/app-providers';
import { OperatingShell } from '@/components/operating-shell/operating-shell';

export const metadata: Metadata = {
  title: 'Inncosa Rentas',
  description: 'Control de rentas de máquinas y equipos de Ferretería Inncosa.',
};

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
        <AppProviders><OperatingShell>{children}</OperatingShell></AppProviders>
      </body>
    </html>
  );
}

