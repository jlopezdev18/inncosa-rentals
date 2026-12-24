"use client";

import {
  Alert,
  Box,
  Button,
  Card,
  Center,
  Chip,
  Group,
  ScrollArea,
  Skeleton,
  Stack,
  Table,
  Text,
  TextInput,
  ThemeIcon,
  Title,
} from "@mantine/core";
import {
  IconAlertCircle,
  IconEdit,
  IconPlus,
  IconRefresh,
  IconSearch,
  IconTools,
} from "@tabler/icons-react";
import Link from "next/link";
import { useState } from "react";

import { useAuth } from "@/features/auth/auth-context";
import { EquipmentCode } from "./equipment-code";
import { EquipmentPeriods } from "./equipment-periods";
import { EquipmentStatusBadge } from "./equipment-status-badge";
import { useEquipmentList } from "./queries";
import { equipmentStatuses, type Equipment } from "./types";
import styles from "./equipment-list.module.css";

function EditEquipmentLink({ equipment }: { equipment: Equipment }) {
  const { can } = useAuth();
  // Someone who may only change the status reaches the same screen, which then shows only the status.
  const editLabel = can('EQUIPMENT_EDIT') ? 'Editar' : can('EQUIPMENT_STATUS') ? 'Estado' : null;
  return (
    <Group gap="xs">
      {can('CALENDAR_VIEW') ? (
        <Button
          component={Link}
          href={`/equipment/${equipment.id}/calendar`}
          variant="light"
          size="xs"
          aria-label={`Calendario de ${equipment.name}`}
        >
          Calendario
        </Button>
      ) : null}
      {editLabel ? (
        <Button
          component={Link}
          href={`/equipment/${equipment.id}/edit`}
          variant="light"
          size="xs"
          leftSection={<IconEdit size={16} />}
          aria-label={`${editLabel} ${equipment.name}`}
        >
          {editLabel}
        </Button>
      ) : null}
    </Group>
  );
}

export function EquipmentList() {
  const { can } = useAuth();
  const canCreate = can('EQUIPMENT_EDIT');
  const query = useEquipmentList();
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState<string>("all");
  const equipment = query.data ?? [];
  const normalizedSearch = search.trim().toLocaleLowerCase("es");
  const filtered = equipment.filter(
    (item) =>
      (status === "all" || item.displayStatus === status) &&
      [item.name, item.code, item.brand ?? "", item.model ?? ""].some((value) =>
        value.toLocaleLowerCase("es").includes(normalizedSearch),
      ),
  );
  const statusCounts = Object.keys(equipmentStatuses)
    .map((value) => ({
      value,
      label: equipmentStatuses[value as keyof typeof equipmentStatuses].label,
      count: equipment.filter((item) => item.displayStatus === value).length,
    }))
    .filter((entry) => entry.count > 0);

  return (
    <Stack gap="lg">
      <Group justify="space-between" align="flex-end">
        <Box>
          <Title order={1} size="h2">
            Máquinas
          </Title>
          <Text c="dimmed">
            Estado y fechas ocupadas de cada máquina.
          </Text>
        </Box>
        {canCreate ? (
          <Button
            component={Link}
            href="/equipment/new"
            leftSection={<IconPlus size={18} />}
          >
            Nueva máquina
          </Button>
        ) : null}
      </Group>

      {query.isError ? (
        <Alert
          color="red"
          title="No pudimos cargar las máquinas"
          icon={<IconAlertCircle size={18} />}
          role="alert"
        >
          <Text size="sm" mb="sm">
            {query.error.message}
          </Text>
          <Button
            color="red"
            variant="light"
            size="xs"
            onClick={() => void query.refetch()}
            loading={query.isFetching}
          >
            Reintentar
          </Button>
        </Alert>
      ) : null}

      {query.isPending ? (
        <Card withBorder role="status" aria-label="Cargando máquinas">
          <Stack>
            <Text c="dimmed">Cargando máquinas…</Text>
            <Skeleton height={42} />
            <Skeleton height={42} />
            <Skeleton height={42} />
          </Stack>
        </Card>
      ) : query.data ? (
        <Card withBorder padding="md">
          <Stack gap="sm">
            <TextInput
              aria-label="Buscar máquinas"
              placeholder="Buscar por nombre, código, marca o modelo"
              leftSection={<IconSearch size={18} />}
              value={search}
              onChange={(event) => setSearch(event.currentTarget.value)}
              type="search"
            />
            <ScrollArea type="never">
              <Chip.Group value={status ?? "all"} onChange={(value) => setStatus(value as string)}>
                <Group gap="xs" wrap="nowrap" pb={2}>
                  <Chip value="all" variant="outline">Todas {equipment.length}</Chip>
                  {statusCounts.map((entry) => (
                    <Chip key={entry.value} value={entry.value} variant="outline">
                      {entry.label} {entry.count}
                    </Chip>
                  ))}
                </Group>
              </Chip.Group>
            </ScrollArea>
          </Stack>
          <Group justify="space-between" my="lg">
            <Text size="sm" c="dimmed" aria-live="polite">
              {filtered.length} de {equipment.length} máquinas
            </Text>
            <Button
              variant="subtle"
              size="xs"
              leftSection={<IconRefresh size={16} />}
              loading={query.isFetching}
              onClick={() => void query.refetch()}
            >
              Actualizar
            </Button>
          </Group>

          {filtered.length === 0 ? (
            <Center py="xl">
              <Stack align="center" gap="sm">
                <ThemeIcon size={56} radius="xl" variant="light" color="gray">
                  <IconTools size={28} />
                </ThemeIcon>
                <Title order={3} size="h4">
                  {equipment.length === 0
                    ? "Registra tu primera máquina"
                    : "No hay coincidencias"}
                </Title>
                <Text c="dimmed" ta="center">
                  {equipment.length === 0
                    ? "Agrega el equipo para comenzar a organizar tus rentas."
                    : "Prueba otro nombre o cambia el filtro de estado."}
                </Text>
                {equipment.length === 0 && canCreate ? (
                  <Button
                    component={Link}
                    href="/equipment/new"
                    leftSection={<IconPlus size={18} />}
                  >
                    Registrar máquina
                  </Button>
                ) : (
                  <Button
                    variant="light"
                    onClick={() => {
                      setSearch("");
                      setStatus("all");
                    }}
                  >
                    Limpiar filtros
                  </Button>
                )}
              </Stack>
            </Center>
          ) : (
            <>
              <Box className={styles.desktopTable}>
                <Table.ScrollContainer minWidth={960}>
                  <Table verticalSpacing="md" highlightOnHover>
                    <Table.Caption>
                      Inventario de máquinas de Inncosa
                    </Table.Caption>
                    <Table.Thead>
                      <Table.Tr>
                        <Table.Th>Código</Table.Th>
                        <Table.Th>Máquina</Table.Th>
                        <Table.Th>Marca / modelo</Table.Th>
                        <Table.Th>Año</Table.Th>
                        <Table.Th>Estado</Table.Th>
                        <Table.Th>Fechas</Table.Th>
                        <Table.Th>Acciones</Table.Th>
                      </Table.Tr>
                    </Table.Thead>
                    <Table.Tbody>
                      {filtered.map((item) => (
                        <Table.Tr key={item.id}>
                          <Table.Td>
                            <EquipmentCode code={item.code} />
                          </Table.Td>
                          <Table.Td maw={320}>
                            <Text fw={600} size="sm" className={styles.name}>
                              {item.name}
                            </Text>
                            <Text
                              size="xs"
                              c="dimmed"
                              lineClamp={2}
                              className={styles.name}
                            >
                              {item.description}
                            </Text>
                          </Table.Td>
                          <Table.Td>
                            <Text size="sm" className={styles.name}>
                              {[item.brand, item.model]
                                .filter(Boolean)
                                .join(" · ") || "Sin especificar"}
                            </Text>
                          </Table.Td>
                          <Table.Td>{item.year ?? "—"}</Table.Td>
                          <Table.Td>
                            <EquipmentStatusBadge status={item.displayStatus} />
                          </Table.Td>
                          <Table.Td>
                            <EquipmentPeriods periods={item.periods} />
                          </Table.Td>
                          <Table.Td>
                            <EditEquipmentLink equipment={item} />
                          </Table.Td>
                        </Table.Tr>
                      ))}
                    </Table.Tbody>
                  </Table>
                </Table.ScrollContainer>
              </Box>
              <Box className={styles.mobileList}>
                <Stack>
                  {filtered.map((item) => (
                    <Card key={item.id} withBorder padding="md">
                      <Group justify="space-between" mb="sm">
                        <EquipmentCode code={item.code} />
                        <EquipmentStatusBadge status={item.displayStatus} />
                      </Group>
                      <Text fw={600} className={styles.name}>
                        {item.name}
                      </Text>
                      <Text
                        size="sm"
                        c="dimmed"
                        lineClamp={3}
                        className={styles.name}
                      >
                        {item.description}
                      </Text>
                      <Text
                        size="xs"
                        c="dimmed"
                        my="sm"
                        className={styles.name}
                      >
                        {[item.brand, item.model, item.year]
                          .filter((value) => value !== null && value !== "")
                          .join(" · ") || "Sin marca, modelo ni año"}
                      </Text>
                      {item.periods.length > 0 ? (
                        <Box mb="sm">
                          <Text size="xs" fw={600} c="dimmed" mb={4}>
                            Fechas
                          </Text>
                          <EquipmentPeriods periods={item.periods} />
                        </Box>
                      ) : null}
                      <EditEquipmentLink equipment={item} />
                    </Card>
                  ))}
                </Stack>
              </Box>
            </>
          )}
        </Card>
      ) : null}
    </Stack>
  );
}
