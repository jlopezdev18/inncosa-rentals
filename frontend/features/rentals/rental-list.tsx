"use client";

import {
  Alert,
  Box,
  Button,
  Card,
  Group,
  SimpleGrid,
  Skeleton,
  Stack,
  Table,
  Text,
  Title,
} from "@mantine/core";
import { IconAlertCircle, IconPlus } from "@tabler/icons-react";
import Link from "next/link";
import { useRentalList } from "./queries";
import { RentalStatusBadge } from "./rental-status-badge";
import { FinancialStatusBadge } from "./financial-status-badge";
import { formatMoney } from "./types";

export function RentalList() {
  const query = useRentalList();
  return (
    <Stack gap="lg">
      <Group justify="space-between">
        <Box>
          <Title order={1} size="h2">
            Rentas
          </Title>
          <Text c="dimmed">Borradores y reservas de tus clientes.</Text>
        </Box>
        <Button
          component={Link}
          href="/rentals/new"
          leftSection={<IconPlus size={18} />}
        >
          Nueva renta
        </Button>
      </Group>
      {query.isPending ? (
        <Stack role="status" aria-label="Cargando rentas">
          <Skeleton height={100} />
          <Skeleton height={100} />
        </Stack>
      ) : query.isError ? (
        <Stack>
          <Alert
            title="No pudimos cargar las rentas"
            color="red"
            icon={<IconAlertCircle size={18} />}
            role="alert"
          >
            {query.error.message}
          </Alert>
          <Button
            onClick={() => void query.refetch()}
            loading={query.isFetching}
          >
            Reintentar
          </Button>
        </Stack>
      ) : query.data.length === 0 ? (
        <Card withBorder padding="xl">
          <Stack align="center">
            <Title order={2} size="h3">
              Todavía no hay rentas
            </Title>
            <Text c="dimmed">
              Crea un borrador y agrega las máquinas del cliente.
            </Text>
            <Button component={Link} href="/rentals/new">
              Crear primera renta
            </Button>
          </Stack>
        </Card>
      ) : (
        <>
          <Card withBorder visibleFrom="sm">
            <Table.ScrollContainer minWidth={650}>
              <Table verticalSpacing="md">
                <Table.Thead>
                  <Table.Tr>
                    <Table.Th>Cliente</Table.Th>
                    <Table.Th>Estado</Table.Th>
                    <Table.Th>Máquinas</Table.Th>
                    <Table.Th>Total / saldo</Table.Th>
                    <Table.Th>Estado financiero</Table.Th>
                    <Table.Th>Detalle</Table.Th>
                  </Table.Tr>
                </Table.Thead>
                <Table.Tbody>
                  {query.data.map((rental) => (
                    <Table.Tr key={rental.id}>
                      <Table.Td>{rental.clientName}</Table.Td>
                      <Table.Td>
                        <RentalStatusBadge status={rental.status} />
                      </Table.Td>
                      <Table.Td>{rental.items.length}</Table.Td>
                      <Table.Td>
                        {formatMoney(rental.grandTotal)}
                        <Text size="xs" c="dimmed">
                          Saldo: {formatMoney(rental.pendingBalance)}
                        </Text>
                      </Table.Td>
                      <Table.Td>
                        <FinancialStatusBadge status={rental.financialStatus} />
                      </Table.Td>
                      <Table.Td>
                        <Button
                          component={Link}
                          href={`/rentals/${rental.id}`}
                          variant="light"
                          size="xs"
                          aria-label={`Ver renta de ${rental.clientName}`}
                        >
                          Ver renta
                        </Button>
                      </Table.Td>
                    </Table.Tr>
                  ))}
                </Table.Tbody>
              </Table>
            </Table.ScrollContainer>
          </Card>
          <SimpleGrid cols={1} hiddenFrom="sm">
            {query.data.map((rental) => (
              <Card withBorder key={rental.id} padding="lg">
                <Stack>
                  <Group justify="space-between">
                    <Text fw={600}>{rental.clientName}</Text>
                    <RentalStatusBadge status={rental.status} />
                  </Group>
                  <Text size="sm">
                    {rental.items.length} máquinas ·{" "}
                    {formatMoney(rental.grandTotal)}
                  </Text>
                  <Group justify="space-between">
                    <Text size="sm">
                      Saldo: {formatMoney(rental.pendingBalance)}
                    </Text>
                    <FinancialStatusBadge status={rental.financialStatus} />
                  </Group>
                  <Button
                    component={Link}
                    href={`/rentals/${rental.id}`}
                    variant="light"
                    aria-label={`Ver renta de ${rental.clientName}`}
                  >
                    Ver renta
                  </Button>
                </Stack>
              </Card>
            ))}
          </SimpleGrid>
        </>
      )}
    </Stack>
  );
}
