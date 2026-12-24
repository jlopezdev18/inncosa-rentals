'use client';

import { Alert, Anchor, Badge, Box, Button, Skeleton, Stack, Text, Title } from '@mantine/core';
import {
  IconAlertTriangle, IconCalendarWeek, IconChevronRight, IconPlus, IconShieldCheck, IconTools, IconTruckDelivery,
  IconUserPlus, type Icon,
} from '@tabler/icons-react';
import Link from 'next/link';

import { useAuth, useCurrentUser } from '@/features/auth/auth-context';
import type { Permission } from '@/features/auth/types';
import { addDays } from '@/features/calendar/dates';
import { useCalendar } from '@/features/calendar/queries';
import type { CalendarEvent, EventType } from '@/features/calendar/types';
import { EquipmentCode } from '@/features/equipment/equipment-code';
import { useBalancesReport } from '@/features/reports/queries';
import { formatMoney, todayInHonduras } from '@/features/rentals/types';

import styles from './today-view.module.css';

const types: EventType[] = ['RENTAL', 'DELIVERY', 'EXPECTED_RETURN'];
const upcomingDays = 6;

const longDate = new Intl.DateTimeFormat('es-HN', { weekday: 'long', day: 'numeric', month: 'long', timeZone: 'UTC' });
const shortDate = new Intl.DateTimeFormat('es-HN', { weekday: 'long', day: 'numeric', timeZone: 'UTC' });
const asDate = (date: string) => new Date(`${date}T00:00:00Z`);
const capitalize = (text: string) => text.charAt(0).toLocaleUpperCase('es') + text.slice(1);
const plural = (count: number, one: string, many: string) => `${count} ${count === 1 ? one : many}`;

function EventRow({ event, trailing }: Readonly<{ event: CalendarEvent; trailing?: React.ReactNode }>) {
  const { can } = useAuth();
  const linked = Boolean(event.rentalId) && can('RENTALS_VIEW');
  const content = (
    <>
      <EquipmentCode code={event.equipmentCode} />
      <Box className={styles.rowText}>
        <Text fw={600} size="sm" lineClamp={1}>{event.equipmentName}</Text>
        <Text size="sm" c="dimmed" lineClamp={1}>{event.clientName ?? 'Sin cliente'}</Text>
      </Box>
      {trailing}
      {linked ? <IconChevronRight size={18} className={styles.chevron} aria-hidden /> : null}
    </>
  );
  return linked ? (
    <Link href={`/rentals/${event.rentalId}`} className={styles.row}
      aria-label={`${event.equipmentCode} ${event.equipmentName}, ${event.clientName ?? 'sin cliente'}. Ver renta`}>
      {content}
    </Link>
  ) : <div className={styles.row}>{content}</div>;
}

function Section({ title, count, empty, tone, children }: Readonly<{
  title: string; count: number; empty: string; tone?: 'alert'; children: React.ReactNode;
}>) {
  return (
    <section className={`${styles.section}${tone === 'alert' ? ` ${styles.alert}` : ''}`} aria-label={title}>
      <header className={styles.sectionHeader}>
        <Title order={2} size="h4" className={styles.sectionTitle}>
          {tone === 'alert' ? <IconAlertTriangle size={20} aria-hidden /> : null}
          {title}
        </Title>
        <span className={styles.count} aria-label={plural(count, 'máquina', 'máquinas')}>{count}</span>
      </header>
      {count === 0 ? <Text size="sm" c="dimmed" className={styles.empty}>{empty}</Text> : <div>{children}</div>}
    </section>
  );
}

function Receivable() {
  const query = useBalancesReport({ page: 0, size: 1 });
  if (query.isPending) return <Skeleton height={64} width={200} className={styles.receivable} />;
  if (query.isError) {
    return (
      <Box className={styles.receivable}>
        <Text size="sm" c="dimmed">No pudimos consultar el saldo por cobrar.</Text>
        <Anchor component="button" size="sm" onClick={() => void query.refetch()}>Reintentar</Anchor>
      </Box>
    );
  }
  const { summary, total } = query.data;
  return (
    <Box className={styles.receivable}>
      <Text size="sm" c="dimmed">Por cobrar</Text>
      <Text className={`${styles.amount} money`}>{formatMoney(summary.pendingBalance)}</Text>
      <Text size="sm">
        {total === 0 ? 'Ninguna renta con saldo pendiente.' : <>
          En {plural(total, 'renta', 'rentas')}.{' '}
          <Anchor component={Link} href="/reports?tab=balances" fw={600}>Ver saldos</Anchor>
        </>}
      </Text>
    </Box>
  );
}

type Shortcut = { label: string; description: string; href: string; icon: Icon; permission: Permission; primary?: boolean };

/** What a USER opens most, limited to what they may do. */
const shortcuts: Shortcut[] = [
  { label: 'Nueva renta', description: 'Registrar una renta para un cliente.', href: '/rentals/new', icon: IconPlus,
    permission: 'RENTALS_CREATE', primary: true },
  { label: 'Nuevo cliente', description: 'Agregar un cliente a la lista.', href: '/clients/new', icon: IconUserPlus,
    permission: 'CLIENTS_CREATE' },
  { label: 'Calendario de máquinas', description: 'Qué máquinas están libres u ocupadas.', href: '/calendar',
    icon: IconCalendarWeek, permission: 'CALENDAR_VIEW' },
  { label: 'Rentas', description: 'Ver las rentas y su estado.', href: '/rentals', icon: IconTruckDelivery,
    permission: 'RENTALS_VIEW' },
  { label: 'Máquinas', description: 'Inventario y estado de cada máquina.', href: '/equipment', icon: IconTools,
    permission: 'EQUIPMENT_VIEW' },
];

function Shortcuts() {
  const { can } = useAuth();
  const allowed = shortcuts.filter((shortcut) => can(shortcut.permission));
  if (allowed.length === 0) return null;
  return (
    <nav className={styles.shortcuts} aria-label="Accesos rápidos">
      {allowed.map((shortcut) => (
        <Link key={shortcut.href} href={shortcut.href}
          className={`${styles.shortcut}${shortcut.primary ? ` ${styles.shortcutPrimary}` : ''}`}>
          <span className={styles.shortcutIcon}><shortcut.icon size={28} aria-hidden /></span>
          <span className={styles.shortcutText}>
            <span className={styles.shortcutLabel}>{shortcut.label}</span>
            <span className={styles.shortcutDescription}>{shortcut.description}</span>
          </span>
          <IconChevronRight size={20} className={styles.shortcutChevron} aria-hidden />
        </Link>
      ))}
    </nav>
  );
}

export function TodayView() {
  const user = useCurrentUser();
  const { can } = useAuth();
  const limited = user.role === 'USER';
  const showAgenda = can('CALENDAR_VIEW');
  const localToday = todayInHonduras();
  const query = useCalendar({ from: localToday, to: addDays(localToday, upcomingDays), types: showAgenda ? types : [] });
  const today = query.data?.today ?? localToday;
  const events = query.data?.events ?? [];

  const overdue = events
    .filter((event) => event.type === 'RENTAL' && event.status === 'OVERDUE')
    .sort((a, b) => b.overdueDays - a.overdueDays);
  const leaving = events.filter((event) => event.type === 'DELIVERY' && event.startDate === today);
  const returning = events.filter((event) =>
    event.type === 'EXPECTED_RETURN' && event.startDate === today && event.status !== 'OVERDUE');
  const upcoming = events
    .filter((event) => (event.type === 'DELIVERY' || event.type === 'EXPECTED_RETURN') && event.startDate > today)
    .sort((a, b) => a.startDate.localeCompare(b.startDate));
  const upcomingByDate = new Map<string, CalendarEvent[]>();
  for (const event of upcoming) upcomingByDate.set(event.startDate, [...(upcomingByDate.get(event.startDate) ?? []), event]);

  const summary = query.data
    ? `Hoy ${leaving.length === 1 ? 'sale' : 'salen'} ${plural(leaving.length, 'máquina', 'máquinas')} y ${returning.length === 1 ? 'regresa' : 'regresan'} ${returning.length}.`
    : null;

  return (
    <Stack gap="lg">
      <header className={styles.top}>
        <Box>
          {limited ? <Text fw={600} c="inncosa.7">Hola, {user.name.split(/\s+/)[0]}</Text> : null}
          <Title order={1} className={styles.date}>{capitalize(longDate.format(asDate(today)))}</Title>
          {summary ? <Text c="dimmed" mt={4}>{summary}</Text> : null}
        </Box>
        {can('REPORTS_VIEW') ? <Receivable /> : null}
        {!limited && can('RENTALS_CREATE') ? (
          <Button component={Link} href="/rentals/new" leftSection={<IconPlus size={18} />} visibleFrom="sm"
            className={styles.newRental}>
            Nueva renta
          </Button>
        ) : null}
      </header>

      {limited ? <Shortcuts /> : null}
      {limited && showAgenda ? <Title order={2} size="h3">Agenda de hoy</Title> : null}

      {query.isError ? (
        <Alert color="red" title="No pudimos cargar la agenda de hoy" role="alert">
          <Text size="sm" mb="sm">{query.error.message}</Text>
          <Button size="xs" variant="light" color="red" onClick={() => void query.refetch()} loading={query.isFetching}>
            Reintentar
          </Button>
        </Alert>
      ) : null}

      {showAgenda && query.isPending ? (
        <Box className={styles.grid} role="status" aria-label="Cargando agenda de hoy">
          <Skeleton height={180} /><Skeleton height={180} /><Skeleton height={180} />
        </Box>
      ) : query.data ? (
        <>
          {overdue.length > 0 ? (
            <Section title="Atrasadas" count={overdue.length} empty="" tone="alert">
              {overdue.map((event) => (
                <EventRow key={event.id} event={event} trailing={
                  <Badge color="red" variant="filled" className={styles.trailing}>
                    {plural(event.overdueDays, 'día', 'días')}
                  </Badge>
                } />
              ))}
            </Section>
          ) : null}

          <Box className={styles.grid}>
            <Section title="Salen hoy" count={leaving.length} empty="Hoy no sale ninguna máquina.">
              {leaving.map((event) => <EventRow key={event.id} event={event} />)}
            </Section>
            <Section title="Regresan hoy" count={returning.length} empty="Hoy no se espera ninguna devolución.">
              {returning.map((event) => <EventRow key={event.id} event={event} />)}
            </Section>
            <Section title={`Próximos ${upcomingDays} días`} count={upcoming.length}
              empty="Sin entregas ni devoluciones en los próximos días.">
              {[...upcomingByDate].map(([date, dayEvents]) => (
                <div key={date}>
                  <Text size="sm" fw={700} className={styles.dayLabel}>{capitalize(shortDate.format(asDate(date)))}</Text>
                  {dayEvents.map((event) => (
                    <EventRow key={event.id} event={event} trailing={
                      <Text size="xs" fw={600} c="dimmed" className={styles.trailing}>
                        {event.type === 'DELIVERY' ? 'Sale' : 'Regresa'}
                      </Text>
                    } />
                  ))}
                </div>
              ))}
            </Section>
          </Box>
          <Text size="sm" c="dimmed">
            <Anchor component={Link} href="/calendar">Abrir el calendario completo</Anchor>
          </Text>
        </>
      ) : null}

      {limited ? (
        <Text size="sm" c="dimmed" className={styles.accessNote}>
          <IconShieldCheck size={16} aria-hidden /> Tu administrador definió a qué tienes acceso.
        </Text>
      ) : null}
    </Stack>
  );
}
