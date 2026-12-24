import { Box } from '@mantine/core';
import { IconBackhoe, IconCalendarEvent, IconCashBanknote } from '@tabler/icons-react';
import Image from 'next/image';

import styles from './auth-layout.module.css';

const highlights = [
  { icon: IconBackhoe, text: 'Disponibilidad de cada equipo al día' },
  { icon: IconCalendarEvent, text: 'Entregas y devoluciones en un calendario' },
  { icon: IconCashBanknote, text: 'Pagos y saldos de cada renta' },
];

/**
 * Screens shown outside the app shell (login, recovery, forced password change): a graphite brand panel
 * beside the form on desktop, a compact brand band above it on phones.
 */
export function AuthLayout({ children }: { children: React.ReactNode }) {
  return (
    <Box component="main" className={styles.page}>
      <section className={styles.hero}>
        <div className={styles.heroInner}>
          <div className={styles.brand}>
            <Image src="/brand/inncosa-logo.png" alt="Inncosa" width={547} height={322} unoptimized priority
              className={styles.logo} />
            <span className={styles.product}>Rentas</span>
          </div>
          <p className={styles.tagline}>Control de rentas de equipo</p>
          <ul className={styles.highlights}>
            {highlights.map(({ icon: Icon, text }) => (
              <li key={text}>
                <span className={styles.highlightIcon}><Icon size={20} stroke={1.8} aria-hidden /></span>
                {text}
              </li>
            ))}
          </ul>
        </div>
        <div className={styles.tape} aria-hidden />
      </section>

      <section className={styles.panel}>
        <div className={styles.column}>
          {children}
          <p className={styles.footer}>© {new Date().getFullYear()} Inncosa</p>
        </div>
      </section>
    </Box>
  );
}
