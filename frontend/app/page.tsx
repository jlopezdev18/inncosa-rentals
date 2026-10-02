'use client';

import {
  Badge,
  Box,
  Button,
  Card,
  Divider,
  Group,
  Progress,
  Stack,
  Table,
  Text,
  Title,
} from '@mantine/core';
import {
  IconClipboardList,
  IconPlus,
} from '@tabler/icons-react';

import Link from 'next/link';

import styles from './page.module.css';

const metrics = [
  { label: 'Disponibles', value: '18', color: 'green' },
  { label: 'Rentadas', value: '7', color: 'orange' },
  { label: 'Atrasadas', value: '2', color: 'red' },
  { label: 'Por vencer', value: '4', color: 'blue' },
];

const rentals = [
  {
    client: 'Constructora Rivera',
    equipment: 'Compactadora EQ-0007',
    status: 'Activa',
    due: '12 sep',
  },
  {
    client: 'Carlos Méndez',
    equipment: 'Rotomartillo EQ-0014',
    status: 'Reservada',
    due: '15 sep',
  },
  {
    client: 'Inversiones Prado',
    equipment: 'Generador EQ-0003',
    status: 'Atrasada',
    due: '08 sep',
  },
];

export default function HomePage() {
  return (
        <Stack gap="lg">
          <Group justify="space-between" align="flex-start">
            <Box>
              <Title order={2}>Panel de rentas</Title>
              <Text c="dimmed">Vista inicial del flujo operativo de Inncosa.</Text>
            </Box>
            <Button component={Link} href="/equipment/new" leftSection={<IconPlus size={18} />} hiddenFrom="xs">
              Nueva máquina
            </Button>
          </Group>

          <Box className={styles.mainGrid}>
            {metrics.map((metric) => (
              <Card key={metric.label} className={styles.metricCard} withBorder radius="md" shadow="sm">
                <Stack gap="xs">
                  <Group justify="space-between">
                    <Text size="sm" c="dimmed">
                      {metric.label}
                    </Text>
                    <Badge color={metric.color} variant="light">
                      Hoy
                    </Badge>
                  </Group>
                  <Title order={2}>{metric.value}</Title>
                  <Progress color={metric.color} value={Number(metric.value) * 4} radius="xl" />
                </Stack>
              </Card>
            ))}
          </Box>

          <Box className={styles.workGrid}>
            <Card withBorder radius="md" shadow="sm">
              <Group justify="space-between" mb="md">
                <Box>
                  <Title order={3}>Rentas recientes</Title>
                  <Text size="sm" c="dimmed">
                    Operaciones que requieren seguimiento.
                  </Text>
                </Box>
                <IconClipboardList size={24} stroke={1.8} />
              </Group>

              <Table.ScrollContainer minWidth={620}>
                <Table verticalSpacing="sm">
                  <Table.Thead>
                    <Table.Tr>
                      <Table.Th>Cliente</Table.Th>
                      <Table.Th>Máquina</Table.Th>
                      <Table.Th>Estado</Table.Th>
                      <Table.Th>Vence</Table.Th>
                    </Table.Tr>
                  </Table.Thead>
                  <Table.Tbody>
                    {rentals.map((rental) => (
                      <Table.Tr key={`${rental.client}-${rental.equipment}`}>
                        <Table.Td>{rental.client}</Table.Td>
                        <Table.Td>{rental.equipment}</Table.Td>
                        <Table.Td>
                          <Badge
                            color={
                              rental.status === 'Atrasada'
                                ? 'red'
                                : rental.status === 'Reservada'
                                  ? 'blue'
                                  : 'orange'
                            }
                            variant="light"
                          >
                            {rental.status}
                          </Badge>
                        </Table.Td>
                        <Table.Td>{rental.due}</Table.Td>
                      </Table.Tr>
                    ))}
                  </Table.Tbody>
                </Table>
              </Table.ScrollContainer>
            </Card>

            <Card withBorder radius="md" shadow="sm">
              <Stack gap="md">
                <Box>
                  <Title order={3}>Agenda</Title>
                  <Text size="sm" c="dimmed">
                    Entregas y devoluciones próximas.
                  </Text>
                </Box>
                <Divider />
                <Group align="flex-start" gap="sm">
                  <Badge color="orange" variant="filled">
                    09:00
                  </Badge>
                  <Box>
                    <Text fw={600}>Entrega de generador</Text>
                    <Text size="sm" c="dimmed">
                      Barrio El Centro
                    </Text>
                  </Box>
                </Group>
                <Group align="flex-start" gap="sm">
                  <Badge color="green" variant="filled">
                    14:30
                  </Badge>
                  <Box>
                    <Text fw={600}>Devolución de compactadora</Text>
                    <Text size="sm" c="dimmed">
                      Revisar condición de entrega
                    </Text>
                  </Box>
                </Group>
              </Stack>
            </Card>
          </Box>
        </Stack>
  );
}

