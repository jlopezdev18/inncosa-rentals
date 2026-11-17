"use client";

import {
  Alert,
  Box,
  Button,
  Card,
  Center,
  Group,
  Select,
  SimpleGrid,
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
  IconArrowRight,
  IconCalendarEvent,
  IconCheck,
  IconEdit,
  IconPlus,
  IconRefresh,
  IconSearch,
  IconTools,
} from "@tabler/icons-react";
import Link from "next/link";
import { useState } from "react";

import { EquipmentPeriods } from "./equipment-periods";
import { EquipmentStatusBadge } from "./equipment-status-badge";
import { useEquipmentList } from "./queries";
import { equipmentStatuses, type Equipment } from "./types";
import styles from "./equipment-list.module.css";

function EditEquipmentLink({ equipment }: { equipment: Equipment }) {
  return (
    <Group gap="xs">
      <Button
        component={Link}
        href={`/equipment/${equipment.id}/calendar`}
        variant="light"
        size="xs"
        aria-label={`Calendario de ${equipment.name}`}
      >
        Calendario
      </Button>
      <Button
        component={Link}
        href={`/equipment/${equipment.id}/edit`}
        variant="light"
        size="xs"
        leftSection={<IconEdit size={16} />}
        aria-label={`Editar ${equipment.name}`}
      >
        Editar
      </Button>
    </Group>
  );
}

export function EquipmentList() {
  const query = useEquipmentList();
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState<string | null>("all");
  const equipment = query.data ?? [];
  const normalizedSearch = search.trim().toLocaleLowerCase("es");
  const filtered = equipment.filter(
    (item) =>
      (status === "all" || item.displayStatus === status) &&
      [item.name, item.code, item.brand ?? "", item.model ?? ""].some((value) =>
        value.toLocaleLowerCase("es").includes(normalizedSearch),
      ),
  );
  const metrics = [
    {
      label: "Total registradas",
      value: equipment.length,
      color: "dark",
      icon: IconTools,
    },
    {
      label: "Disponibles",
      value: equipment.filter((item) => item.displayStatus === "AVAILABLE").length,
      color: "green",
      icon: IconCheck,
    },
    {
      label: "Reservadas",
      value: equipment.filter((item) => item.displayStatus === "RESERVED").length,
      color: "blue",
      icon: IconCalendarEvent,
    },
    {
      label: "Rentadas",
      value: equipment.filter((item) => item.displayStatus === "RENTED").length,
      color: "orange",
      icon: IconArrowRight,
    },
    {
      label: "En mantenimiento",
      value: equipment.filter((item) => item.displayStatus === "MAINTENANCE").length,
      color: "yellow",
      icon: IconTools,
    },
  ];

  return (
    <Stack gap="lg">
      <Group justify="space-between" align="flex-start">
        <Box>
          <Title order={1} size="h2">
            Máquinas
          </Title>
          <Text c="dimmed">
            Consulta y administra el equipo de la ferretería.
          </Text>
        </Box>
        <Button
          component={Link}
          href="/equipment/new"
          leftSection={<IconPlus size={18} />}
        >
          Nueva máquina
        </Button>
      </Group>

      {query.data ? (
        <SimpleGrid cols={{ base: 2, sm: 3, lg: 5 }}>
          {metrics.map((metric) => (
            <Card key={metric.label} withBorder padding="md">
              <Group justify="space-between" wrap="nowrap" mb="sm">
                <Text size="sm" c="dimmed">
                  {metric.label}
                </Text>
                <ThemeIcon variant="light" color={metric.color}>
                  <metric.icon size={18} />
                </ThemeIcon>
              </Group>
              <Text size="xl" fw={700}>
                {metric.value}
              </Text>
            </Card>
          ))}
        </SimpleGrid>
      ) : null}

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
        <Card withBorder padding="lg">
          <Box className={styles.filters}>
            <TextInput
              label="Buscar máquinas"
              placeholder="Nombre, código, marca o modelo"
              leftSection={<IconSearch size={18} />}
              value={search}
              onChange={(event) => setSearch(event.currentTarget.value)}
            />
            <Select
              label="Estado"
              value={status}
              onChange={setStatus}
              allowDeselect={false}
              data={[
                { value: "all", label: "Todos los estados" },
                ...Object.entries(equipmentStatuses).map(
                  ([value, { label }]) => ({ value, label }),
                ),
              ]}
            />
          </Box>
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
                {equipment.length === 0 ? (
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
                            <Text size="sm" fw={600} c="dark">
                              {item.code}
                            </Text>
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
                        <Text c="dark" size="sm" fw={600}>
                          {item.code}
                        </Text>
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
