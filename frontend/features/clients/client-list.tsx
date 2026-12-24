'use client';

import { Alert, Anchor, Box, Button, Card, Center, Group, Skeleton, Stack, Table, Text, TextInput, ThemeIcon, Title } from '@mantine/core';
import { useDebouncedValue } from '@mantine/hooks';
import { IconAlertCircle, IconEdit, IconPlus, IconRefresh, IconSearch, IconUsers } from '@tabler/icons-react';
import Link from 'next/link';
import { useState } from 'react';

import { useAuth } from '@/features/auth/auth-context';
import { useClientList } from './queries';
import type { Client } from './types';
import styles from './client-list.module.css';

function EditClientLink({ client }: { client: Client }) {
  const { can } = useAuth();
  if (!can('CLIENTS_EDIT')) return null;
  return <Button component={Link} href={`/clients/${client.id}/edit`} variant="light" size="xs"
    leftSection={<IconEdit size={16} />} aria-label={`Editar ${client.name}`}>Editar</Button>;
}

export function ClientList() {
  const { can } = useAuth();
  const canCreate = can('CLIENTS_CREATE');
  const [search, setSearch] = useState('');
  const [debouncedSearch] = useDebouncedValue(search.trim(), 250);
  const query = useClientList(debouncedSearch);
  const searching = search.trim() !== debouncedSearch || query.isFetching;
  const clients = query.data ?? [];

  return (
    <Stack gap="lg">
      <Group justify="space-between" align="flex-end">
        <Box><Title order={1} size="h2">Clientes</Title><Text c="dimmed">Datos de contacto y facturación de cada cliente.</Text></Box>
        {canCreate ? <Button component={Link} href="/clients/new" leftSection={<IconPlus size={18} />}>Nuevo cliente</Button> : null}
      </Group>
      <Card withBorder padding="md">
        <TextInput aria-label="Buscar clientes" type="search" placeholder="Buscar por nombre, identidad, teléfono o RTN" leftSection={<IconSearch size={18} />}
          value={search} onChange={(event) => setSearch(event.currentTarget.value)} />
        <Group justify="space-between" my="lg">
          <Text size="sm" c="dimmed" aria-live="polite">{searching ? 'Buscando clientes…' : query.data
            ? `${clients.length} ${clients.length === 1 ? 'cliente' : 'clientes'}${debouncedSearch ? ' encontrados' : ' registrados'}` : 'Clientes'}</Text>
          <Button variant="subtle" size="xs" leftSection={<IconRefresh size={16} />} loading={query.isFetching} onClick={() => void query.refetch()}>Actualizar</Button>
        </Group>
        {query.isError ? (
          <Alert color="red" title="No pudimos cargar los clientes" icon={<IconAlertCircle size={18} />} role="alert" mb="md">
            <Text size="sm" mb="sm">{query.error.message}</Text>
            <Button color="red" variant="light" size="xs" onClick={() => void query.refetch()} loading={query.isFetching}>Reintentar</Button>
          </Alert>
        ) : null}
        {query.isPending || search.trim() !== debouncedSearch ? (
          <Stack role="status" aria-label="Cargando clientes"><Skeleton height={42} /><Skeleton height={42} /><Skeleton height={42} /></Stack>
        ) : query.data ? clients.length === 0 ? (
          <Center py="xl"><Stack align="center" gap="sm">
            <ThemeIcon size={56} radius="xl" variant="light" color="gray"><IconUsers size={28} /></ThemeIcon>
            <Title order={3} size="h4">{debouncedSearch ? 'No hay coincidencias' : 'Registra tu primer cliente'}</Title>
            <Text c="dimmed" ta="center">{debouncedSearch ? 'Prueba otro nombre, identidad, teléfono o RTN.' : 'Agrega un cliente para comenzar a organizar sus rentas.'}</Text>
            {debouncedSearch ? <Button variant="light" onClick={() => setSearch('')}>Limpiar búsqueda</Button>
              : canCreate ? <Button component={Link} href="/clients/new" leftSection={<IconPlus size={18} />}>Registrar cliente</Button> : null}
          </Stack></Center>
        ) : (
          <>
            <Box className={styles.desktopTable}>
              <Table.ScrollContainer minWidth={820}>
                <Table verticalSpacing="md" highlightOnHover>
                  <Table.Caption>Clientes de Inncosa</Table.Caption>
                  <Table.Thead><Table.Tr>
                    <Table.Th>Cliente</Table.Th><Table.Th>Identidad</Table.Th><Table.Th>Teléfono</Table.Th>
                    <Table.Th>RTN</Table.Th><Table.Th>Dirección</Table.Th><Table.Th>Acciones</Table.Th>
                  </Table.Tr></Table.Thead>
                  <Table.Tbody>{clients.map((client) => (
                    <Table.Tr key={client.id}>
                      <Table.Td maw={240}><Text fw={600} size="sm" className={styles.name}>{client.name}</Text><Text size="xs" c="dimmed" className={styles.name}>{client.email}</Text></Table.Td>
                      <Table.Td><Text size="sm" className={styles.name}>{client.identityNumber}</Text></Table.Td>
                      <Table.Td><Text size="sm" className={styles.name}>{client.phone}</Text></Table.Td>
                      <Table.Td><Text size="sm" className={styles.name}>{client.rtn ?? '—'}</Text></Table.Td>
                      <Table.Td maw={260}><Text size="sm" lineClamp={2} className={styles.name}>{client.address ?? 'Sin dirección'}</Text></Table.Td>
                      <Table.Td><EditClientLink client={client} /></Table.Td>
                    </Table.Tr>
                  ))}</Table.Tbody>
                </Table>
              </Table.ScrollContainer>
            </Box>
            <Box className={styles.mobileList}>
              <Stack>{clients.map((client) => (
                <Card key={client.id} withBorder padding="md">
                  <Stack gap="xs">
                    <Text fw={600} className={styles.name}>{client.name}</Text>
                    <Text size="sm" className={styles.name}>Identidad: {client.identityNumber}</Text>
                    <Text size="sm" className={styles.name}>Teléfono: <Anchor href={`tel:${client.phone.replace(/[^\d+]/g, '')}`} fw={600}>{client.phone}</Anchor></Text>
                    {client.rtn ? <Text size="sm" className={styles.name}>RTN: {client.rtn}</Text> : null}
                    {client.email ? <Text size="sm" className={styles.name}>{client.email}</Text> : null}
                    <Text size="sm" c="dimmed" className={styles.name}>{client.address ?? 'Sin dirección'}</Text>
                    <EditClientLink client={client} />
                  </Stack>
                </Card>
              ))}</Stack>
            </Box>
          </>
        ) : null}
      </Card>
    </Stack>
  );
}
