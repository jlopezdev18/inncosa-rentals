'use client';

import { Alert, Badge, Box, Button, Card, Group, List, Skeleton, Stack, Text, ThemeIcon, Title } from '@mantine/core';
import { notifications } from '@mantine/notifications';
import {
  IconAlertCircle, IconBell, IconBellOff, IconCheck, IconDeviceMobile, IconInfoCircle, IconSend,
} from '@tabler/icons-react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useSyncExternalStore } from 'react';

import { useAuth, useCurrentUser } from '@/features/auth/auth-context';

import { pushApi } from './api';
import { disablePush, enablePush, pushState, pushSupport, type PushSupport } from './push';

export const pushKeys = {
  config: ['notifications', 'push', 'config'] as const,
  state: (userId: string) => ['notifications', 'push', 'state', userId] as const,
};

const events = [
  'Devolución hoy y devolución mañana de cada renta.',
  'Devolución vencida: la fecha pasó y no hay devolución ni extensión.',
  'Renta extendida, cuando otra persona registra una extensión.',
];

function SupportNotice({ support }: Readonly<{ support: PushSupport }>) {
  if (support === 'needs-install') {
    return (
      <Alert color="blue" icon={<IconDeviceMobile size={18} />} title="Primero instala la app">
        <Text size="sm">
          En iPhone y iPad las notificaciones solo funcionan con la app instalada (iOS 16.4 o posterior). En Safari, toca
          Compartir → Agregar a inicio, abre Inncosa desde el ícono y vuelve a esta pantalla.
        </Text>
      </Alert>
    );
  }
  if (support === 'insecure') {
    return (
      <Alert color="yellow" icon={<IconAlertCircle size={18} />} title="Se necesita una conexión segura">
        <Text size="sm">Las notificaciones solo funcionan cuando la app se abre con https://.</Text>
      </Alert>
    );
  }
  return (
    <Alert color="gray" icon={<IconBellOff size={18} />} title="Este navegador no admite notificaciones">
      <Text size="sm">Prueba con Chrome, Edge, Firefox o Safari actualizados.</Text>
    </Alert>
  );
}

const noSubscription = () => () => {};

export function NotificationsView() {
  const user = useCurrentUser();
  const { can } = useAuth();
  const queryClient = useQueryClient();
  // Null while rendering on the server, where the browser cannot be asked.
  const support = useSyncExternalStore<PushSupport | null>(noSubscription, pushSupport, () => null);

  const config = useQuery({ queryKey: pushKeys.config, queryFn: ({ signal }) => pushApi.config(signal), staleTime: 5 * 60_000 });
  const publicKey = config.data?.publicKey ?? null;
  const state = useQuery({
    queryKey: pushKeys.state(user.id),
    queryFn: () => pushState(user.id, publicKey),
    enabled: support === 'supported' && config.isSuccess,
  });

  const refreshState = () => queryClient.invalidateQueries({ queryKey: pushKeys.state(user.id) });

  const enable = useMutation({
    mutationFn: () => enablePush(user.id, publicKey!),
    onSuccess: (permission) => {
      if (permission === 'granted') {
        notifications.show({ title: 'Notificaciones activadas', message: 'Este dispositivo recibirá los avisos.', color: 'green', icon: <IconCheck size={18} /> });
      }
    },
    onSettled: refreshState,
  });
  const disable = useMutation({ mutationFn: disablePush, onSettled: refreshState });
  const test = useMutation({ mutationFn: pushApi.sendTest });

  const seesRentals = (['RENTALS_VIEW', 'RENTALS_CREATE', 'RENTALS_EDIT', 'PAYMENTS_REGISTER'] as const).some(can);
  const error = enable.error ?? disable.error ?? test.error;
  const loading = support === null || config.isPending || (support === 'supported' && config.isSuccess && state.isPending);

  let body: React.ReactNode;
  if (loading) {
    body = <Skeleton height={96} radius="md" />;
  } else if (config.isError) {
    body = (
      <Alert color="red" icon={<IconAlertCircle size={18} />}>
        <Text size="sm" mb="xs">{config.error.message}</Text>
        <Button size="xs" variant="default" onClick={() => void config.refetch()}>Reintentar</Button>
      </Alert>
    );
  } else if (!config.data?.enabled) {
    body = (
      <Alert color="gray" icon={<IconInfoCircle size={18} />} title="Todavía no disponibles">
        <Text size="sm">El servidor aún no tiene configuradas las notificaciones. Pídeselo al administrador del sistema.</Text>
      </Alert>
    );
  } else if (support !== 'supported') {
    body = <SupportNotice support={support} />;
  } else if (state.data?.permission === 'denied') {
    body = (
      <Alert color="yellow" icon={<IconBellOff size={18} />} title="Bloqueaste las notificaciones">
        <Text size="sm">
          Actívalas para este sitio en la configuración del navegador (el candado junto a la dirección, o Ajustes → Notificaciones
          en el teléfono) y vuelve a esta pantalla.
        </Text>
      </Alert>
    );
  } else if (state.data?.subscribed) {
    body = (
      <Stack gap="sm">
        <Group gap="xs"><Badge color="green" variant="light" leftSection={<IconBell size={14} />}>Activadas en este dispositivo</Badge></Group>
        <Group gap="sm">
          <Button leftSection={<IconSend size={18} />} loading={test.isPending} onClick={() => test.mutate()}>
            Enviar notificación de prueba
          </Button>
          <Button variant="default" leftSection={<IconBellOff size={18} />} loading={disable.isPending} onClick={() => disable.mutate()}>
            Desactivar
          </Button>
        </Group>
        {test.isSuccess ? (
          <Text size="sm" c="dimmed" role="status">
            {test.data.delivered > 0 ? 'Enviada. Debería aparecer en unos segundos.' : 'El servicio de notificaciones no la aceptó. Desactívalas y vuelve a activarlas.'}
          </Text>
        ) : null}
      </Stack>
    );
  } else {
    body = (
      <Button size="md" leftSection={<IconBell size={18} />} loading={enable.isPending} onClick={() => enable.mutate()}>
        Activar en este dispositivo
      </Button>
    );
  }

  return (
    <Box maw={560} mx="auto">
      <Card withBorder padding="xl">
        <Stack gap="md">
          <Group gap="sm" wrap="nowrap">
            <ThemeIcon size={40} radius="md" variant="light"><IconBell size={22} /></ThemeIcon>
            <div>
              <Title order={1} size="h2">Notificaciones</Title>
              <Text c="dimmed" size="sm">Avisos en este dispositivo, aunque la app esté cerrada.</Text>
            </div>
          </Group>
          {error ? <Alert color="red" icon={<IconAlertCircle size={18} />} role="alert">{error.message}</Alert> : null}
          {body}
          <div>
            <Text fw={600} size="sm" mb={4}>Recibirás</Text>
            <List size="sm" spacing={4}>
              {events.map((event) => <List.Item key={event}>{event}</List.Item>)}
            </List>
            {seesRentals ? null : (
              <Text size="sm" c="dimmed" mt="xs">Tu usuario no tiene acceso a las rentas, así que solo te llegarán las pruebas.</Text>
            )}
          </div>
          <Text size="xs" c="dimmed">
            Se activan por dispositivo. Al cerrar sesión se desactivan en este dispositivo para que nadie más vea tus avisos.
          </Text>
        </Stack>
      </Card>
    </Box>
  );
}
