"use client";

import {
  Alert,
  Box,
  Button,
  Chip,
  Group,
  ScrollArea,
  Skeleton,
  Stack,
  Table,
  Text,
  TextInput,
  Title,
} from "@mantine/core";
import { IconAlertCircle, IconPlus, IconSearch } from "@tabler/icons-react";
import Link from "next/link";
import { useState } from "react";

import { useAuth } from "@/features/auth/auth-context";
import { EquipmentCode } from "@/features/equipment/equipment-code";
import { formatDateRange } from "@/features/equipment/types";
import { useRentalList } from "./queries";
import { RentalStatusBadge } from "./rental-status-badge";
import { FinancialStatusBadge } from "./financial-status-badge";
import { formatMoney, rentalDays, rentalStatuses, todayInHonduras, type Rental, type RentalStatus } from "./types";
import styles from "./rental-list.module.css";

/** Order of attention: what needs action first. */
const statusOrder: RentalStatus[] = ["OVERDUE", "ACTIVE", "RESERVED", "DRAFT", "RETURNED", "CANCELLED"];
const visiblePlates = 3;

type Row = Rental & { start: string | null; end: string | null; overdueDays: number };

function toRow(rental: Rental, today: string): Row {
  const starts = rental.items.map((item) => item.startDate).sort();
  const ends = rental.items.map((item) => item.expectedReturnDate).sort();
  const overdueEnds = rental.items
    .filter((item) => item.status === "OVERDUE" && !item.actualReturnDate)
    .map((item) => item.expectedReturnDate).sort();
  return {
    ...rental,
    start: starts[0] ?? null,
    end: ends[ends.length - 1] ?? null,
    overdueDays: overdueEnds.length ? rentalDays(overdueEnds[0], today) ?? 0 : 0,
  };
}

function Plates({ rental }: Readonly<{ rental: Rental }>) {
  const extra = rental.items.length - visiblePlates;
  return (
    <Group gap={6} wrap="wrap">
      {rental.items.slice(0, visiblePlates).map((item) => <EquipmentCode key={item.id} code={item.equipmentCode} size="sm" />)}
      {extra > 0 ? <Text size="xs" fw={600} c="dimmed">+{extra}</Text> : null}
    </Group>
  );
}

function Dates({ row }: Readonly<{ row: Row }>) {
  if (!row.start || !row.end) return <Text size="sm" c="dimmed">Sin fechas</Text>;
  return (
    <Box>
      <Text size="sm" style={{ whiteSpace: "nowrap" }}>{formatDateRange(row.start, row.end)}</Text>
      {row.overdueDays > 0 ? (
        <Text size="xs" fw={700} c="red.7">
          {row.overdueDays} {row.overdueDays === 1 ? "día" : "días"} de atraso
        </Text>
      ) : null}
    </Box>
  );
}

export function RentalList() {
  const { can } = useAuth();
  const query = useRentalList();
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState<string>("all");
  const today = todayInHonduras();
  const rows = (query.data ?? [])
    .map((rental) => toRow(rental, today))
    .sort((a, b) => statusOrder.indexOf(a.status) - statusOrder.indexOf(b.status)
      || (a.end ?? "").localeCompare(b.end ?? ""));
  const counts = new Map<RentalStatus, number>();
  for (const row of rows) counts.set(row.status, (counts.get(row.status) ?? 0) + 1);
  const term = search.trim().toLocaleLowerCase("es");
  const filtered = rows.filter((row) =>
    (status === "all" || row.status === status)
    && (!term || row.clientName.toLocaleLowerCase("es").includes(term)
      || row.items.some((item) => `${item.equipmentCode} ${item.equipmentName}`.toLocaleLowerCase("es").includes(term))));

  return (
    <Stack gap="lg">
      <Group justify="space-between" align="flex-end">
        <Box>
          <Title order={1} size="h2">Rentas</Title>
          <Text c="dimmed">Las atrasadas aparecen primero.</Text>
        </Box>
        {can("RENTALS_CREATE") ? (
          <Button component={Link} href="/rentals/new" leftSection={<IconPlus size={18} />} visibleFrom="sm">
            Nueva renta
          </Button>
        ) : null}
      </Group>

      {query.isPending ? (
        <Stack role="status" aria-label="Cargando rentas">
          <Skeleton height={44} />
          <Skeleton height={110} />
          <Skeleton height={110} />
        </Stack>
      ) : query.isError ? (
        <Alert title="No pudimos cargar las rentas" color="red" icon={<IconAlertCircle size={18} />} role="alert">
          <Text size="sm" mb="sm">{query.error.message}</Text>
          <Button color="red" variant="light" size="xs" onClick={() => void query.refetch()} loading={query.isFetching}>
            Reintentar
          </Button>
        </Alert>
      ) : rows.length === 0 ? (
        <Box className={styles.emptyBox}>
          <Title order={2} size="h3">Todavía no hay rentas</Title>
          <Text c="dimmed">Crea un borrador y agrega las máquinas del cliente.</Text>
          {can("RENTALS_CREATE") ? (
            <Button component={Link} href="/rentals/new" leftSection={<IconPlus size={18} />}>Crear primera renta</Button>
          ) : null}
        </Box>
      ) : (
        <>
          <Stack gap="sm">
            <TextInput
              aria-label="Buscar rentas"
              placeholder="Buscar por cliente o máquina"
              leftSection={<IconSearch size={18} />}
              value={search}
              onChange={(event) => setSearch(event.currentTarget.value)}
              type="search"
            />
            <ScrollArea type="never" offsetScrollbars={false}>
              <Chip.Group value={status} onChange={(value) => setStatus(value as string)}>
                <Group gap="xs" wrap="nowrap" className={styles.chips}>
                  <Chip value="all" variant="outline">Todas {rows.length}</Chip>
                  {statusOrder.filter((value) => counts.get(value)).map((value) => (
                    <Chip key={value} value={value} variant="outline" color={value === "OVERDUE" ? "red" : undefined}>
                      {rentalStatuses[value].label} {counts.get(value)}
                    </Chip>
                  ))}
                </Group>
              </Chip.Group>
            </ScrollArea>
          </Stack>

          {filtered.length === 0 ? (
            <Box className={styles.emptyBox}>
              <Title order={2} size="h4">No hay coincidencias</Title>
              <Text c="dimmed">Prueba otro cliente o código de máquina, o cambia el estado.</Text>
              <Button variant="light" onClick={() => { setSearch(""); setStatus("all"); }}>Limpiar filtros</Button>
            </Box>
          ) : (
            <>
              <Box className={`${styles.tableBox} ${styles.desktop}`}>
                <Table.ScrollContainer minWidth={860}>
                  <Table verticalSpacing="sm" highlightOnHover>
                    <Table.Thead>
                      <Table.Tr>
                        <Table.Th>Cliente</Table.Th>
                        <Table.Th>Máquinas</Table.Th>
                        <Table.Th>Fechas</Table.Th>
                        <Table.Th>Estado</Table.Th>
                        <Table.Th ta="right">Total</Table.Th>
                        <Table.Th ta="right">Saldo</Table.Th>
                        <Table.Th>Pago</Table.Th>
                      </Table.Tr>
                    </Table.Thead>
                    <Table.Tbody>
                      {filtered.map((row) => (
                        <Table.Tr key={row.id} className={`${styles.row}${row.status === "OVERDUE" ? ` ${styles.overdue}` : ""}`}>
                          <Table.Td>
                            <Link href={`/rentals/${row.id}`} className={styles.rowLink}>{row.clientName}</Link>
                          </Table.Td>
                          <Table.Td><Plates rental={row} /></Table.Td>
                          <Table.Td><Dates row={row} /></Table.Td>
                          <Table.Td><RentalStatusBadge status={row.status} /></Table.Td>
                          <Table.Td ta="right" className="money">{formatMoney(row.grandTotal)}</Table.Td>
                          <Table.Td ta="right" fw={row.pendingBalance > 0 ? 700 : 400} className="money">
                            {formatMoney(row.pendingBalance)}
                          </Table.Td>
                          <Table.Td><FinancialStatusBadge status={row.financialStatus} /></Table.Td>
                        </Table.Tr>
                      ))}
                    </Table.Tbody>
                  </Table>
                </Table.ScrollContainer>
              </Box>

              <Stack gap="sm" className={styles.mobile}>
                {filtered.map((row) => (
                  <Link key={row.id} href={`/rentals/${row.id}`}
                    className={`${styles.card}${row.status === "OVERDUE" ? ` ${styles.overdue}` : ""}`}>
                    <Group justify="space-between" wrap="nowrap" align="flex-start">
                      <Text fw={700} className={styles.wrap}>{row.clientName}</Text>
                      <RentalStatusBadge status={row.status} />
                    </Group>
                    <Plates rental={row} />
                    <Dates row={row} />
                    <Group justify="space-between" wrap="nowrap" className={styles.cardMoney}>
                      <Box>
                        <Text size="xs" c="dimmed">Saldo</Text>
                        <Text fw={700} className="money">{formatMoney(row.pendingBalance)}</Text>
                      </Box>
                      <Box ta="right">
                        <Text size="xs" c="dimmed">Total</Text>
                        <Text size="sm" className="money">{formatMoney(row.grandTotal)}</Text>
                      </Box>
                    </Group>
                  </Link>
                ))}
              </Stack>
            </>
          )}
          <Text size="sm" c="dimmed" aria-live="polite">
            {filtered.length} de {rows.length} rentas
          </Text>
        </>
      )}
    </Stack>
  );
}
