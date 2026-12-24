"use client";

import FullCalendar, {
  type CalendarRef,
  type DatesSetInfo,
} from "@fullcalendar/react";
import dayGridPlugin from "@fullcalendar/react/daygrid";
import listPlugin from "@fullcalendar/react/list";
import esLocale from "@fullcalendar/react/locales/es";
import themePlugin from "@fullcalendar/react/themes/classic";
import {
  Alert,
  Badge,
  Box,
  Button,
  Card,
  Collapse,
  Group,
  Modal,
  MultiSelect,
  Select,
  SimpleGrid,
  Stack,
  Text,
  Title,
} from "@mantine/core";
import { useMediaQuery, useMounted } from "@mantine/hooks";
import {
  IconAlertTriangle,
  IconCalendar,
  IconChevronDown,
  IconFilter,
  IconRefresh,
} from "@tabler/icons-react";
import Link from "next/link";
import { useCallback, useRef, useState } from "react";
import { useAuth } from "@/features/auth/auth-context";
import { EquipmentCode } from "@/features/equipment/equipment-code";
import { useEquipmentList } from "@/features/equipment/queries";
import {
  formatDate,
  rentalStatuses,
  todayInHonduras,
  type RentalStatus,
} from "@/features/rentals/types";
import { addDays } from "./dates";
import { useCalendar } from "./queries";
import { eventTypes, type CalendarEvent, type EventType } from "./types";
import styles from "./calendar.module.css";

const allTypes = Object.keys(eventTypes) as EventType[];
/** Event colors come from the theme, so they match the status badges everywhere else. */
function eventColor(event: CalendarEvent) {
  if (event.status === "OVERDUE") return "var(--mantine-color-red-6)";
  if (event.type === "MAINTENANCE") return "var(--mantine-color-yellow-8)";
  if (event.type === "EXTENSION") return "var(--mantine-color-violet-8)";
  return "var(--mantine-color-blue-8)";
}
const overdueLabel = (days: number) =>
  `Atrasada · ${days} ${days === 1 ? "día" : "días"}`;
const labels = Object.entries(rentalStatuses)
  .filter(([value]) => value !== "DRAFT" && value !== "CANCELLED")
  .map(([value, { label }]) => ({ value, label }));

export function CalendarView({
  equipmentId,
  initialDate,
}: {
  equipmentId?: string;
  initialDate?: string;
}) {
  const mounted = useMounted();
  return mounted ? (
    <CalendarContent equipmentId={equipmentId} initialDate={initialDate} />
  ) : (
    <Text role="status">Cargando calendario…</Text>
  );
}

function CalendarContent({
  equipmentId,
  initialDate,
}: {
  equipmentId?: string;
  initialDate?: string;
}) {
  const canViewRentals = useAuth().can("RENTALS_VIEW");
  const machines = useEquipmentList();
  const mobile = useMediaQuery("(max-width: 47.99em)", undefined, {
    getInitialValueInEffect: false,
  });
  const calendar = useRef<CalendarRef>(null);
  const [range, setRange] = useState({ from: "", to: "" });
  const [machine, setMachine] = useState<string | null>(equipmentId ?? null);
  const [types, setTypes] = useState<EventType[]>(allTypes);
  const [status, setStatus] = useState<string | null>(null);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [filtersOpen, setFiltersOpen] = useState(false);
  const activeFilters =
    (!equipmentId && machine ? 1 : 0) + (types.length !== allTypes.length ? 1 : 0) + (status ? 1 : 0);
  const query = useCalendar({
    ...range,
    equipmentId: equipmentId ?? machine ?? undefined,
    types,
    status: (status ?? undefined) as RentalStatus | undefined,
  });
  const selected = query.isError
    ? undefined
    : query.data?.events.find((event) => event.id === selectedId);
  const today = query.data?.today ?? todayInHonduras();
  const datesSet = useCallback((info: DatesSetInfo) => {
    const from = info.startStr.slice(0, 10);
    const to = addDays(info.endStr.slice(0, 10), -1);
    setRange((previous) =>
      previous.from === from && previous.to === to ? previous : { from, to },
    );
  }, []);
  const events =
    types.length && !query.isError
      ? (query.data?.events ?? []).map((event) => ({
          id: event.id,
          title: `${event.title}${event.status === "OVERDUE" ? ` · ${overdueLabel(event.overdueDays)}` : ""}${event.openEnded ? " · Hasta registrar devolución" : ""}`,
          start: event.startDate,
          end: addDays(
            event.endDate && event.endDate < range.to
              ? event.endDate
              : range.to,
            1,
          ),
          allDay: true,
          extendedProps: { record: event },
          color: eventColor(event),
        }))
      : [];
  const machineName = machines.data?.find((item) => item.id === equipmentId);

  return (
    <Stack gap="lg">
      <Group justify="space-between">
        <Box>
          <Title order={1} size="h2">
            {equipmentId ? "Calendario de máquina" : "Calendario general"}
          </Title>
          <Text c="dimmed">
            {equipmentId
              ? machineName
                ? `${machineName.code} · ${machineName.name}`
                : "Consulta la ocupación de esta máquina."
              : "Rentas, fechas previstas y mantenimiento."}
          </Text>
          <Text size="xs" c="dimmed">
            Fechas en hora de Honduras.
          </Text>
        </Box>
        <Button
          component={Link}
          href={equipmentId ? "/equipment" : "/rentals"}
          variant="light"
        >
          {equipmentId ? "Volver a máquinas" : "Ver rentas"}
        </Button>
      </Group>
      <Card withBorder>
        <Stack>
          {mobile ? (
            <Button
              variant="default"
              leftSection={<IconFilter size={18} />}
              rightSection={<IconChevronDown size={16} style={{ transform: filtersOpen ? "rotate(180deg)" : undefined }} />}
              onClick={() => setFiltersOpen((open) => !open)}
              aria-expanded={filtersOpen}
              justify="space-between"
              fullWidth
            >
              {activeFilters ? `Filtros, ${activeFilters} activos` : "Filtros"}
            </Button>
          ) : null}
          <Collapse expanded={!mobile || filtersOpen}>
          <SimpleGrid cols={{ base: 1, sm: equipmentId ? 2 : 3 }}>
            {!equipmentId ? (
              <Select
                label="Máquina"
                placeholder="Todas las máquinas"
                clearable
                searchable
                clearButtonProps={{
                  "aria-label": "Limpiar máquina",
                  "aria-hidden": false,
                  tabIndex: 0,
                }}
                value={machine}
                onChange={setMachine}
                disabled={machines.isPending}
                data={(machines.data ?? []).map((item) => ({
                  value: item.id,
                  label: `${item.code} · ${item.name}`,
                }))}
              />
            ) : null}
            <MultiSelect
              label="Tipos de evento"
              value={types}
              onChange={(values) => setTypes(values as EventType[])}
              clearButtonProps={{
                "aria-label": "Limpiar tipos de evento",
                "aria-hidden": false,
                tabIndex: 0,
              }}
              data={allTypes.map((value) => ({
                value,
                label: eventTypes[value],
              }))}
              clearable
            />
            <Select
              label="Estado de renta"
              placeholder="Todos los estados y mantenimiento"
              value={status}
              onChange={setStatus}
              clearable
              data={labels}
              clearButtonProps={{
                "aria-label": "Limpiar estado de renta",
                "aria-hidden": false,
                tabIndex: 0,
              }}
            />
          </SimpleGrid>
          </Collapse>
          {machines.isError ? (
            <Alert
              color="red"
              title="No pudimos cargar las máquinas"
              role="alert"
            >
              {machines.error.message}
              <Button ml="sm" size="xs" onClick={() => void machines.refetch()}>
                Reintentar máquinas
              </Button>
            </Alert>
          ) : null}
          <Group justify="space-between">
            <Text size="sm" aria-live="polite">
              {query.isFetching
                ? "Actualizando calendario…"
                : `${events.length} eventos`}
            </Text>
            <Button
              variant="subtle"
              size="xs"
              leftSection={<IconRefresh size={16} />}
              disabled={!types.length}
              loading={query.isFetching}
              onClick={() => void query.refetch()}
            >
              Actualizar
            </Button>
          </Group>
          {query.isError ? (
            <Alert
              color="red"
              title="No pudimos cargar el calendario"
              role="alert"
            >
              <Stack>
                <Text>{query.error.message}</Text>
                <Button onClick={() => void query.refetch()}>Reintentar</Button>
              </Stack>
            </Alert>
          ) : null}
          {!types.length ? (
            <Alert color="blue">Selecciona al menos un tipo de evento.</Alert>
          ) : null}
          <Box className={styles.calendar} aria-busy={query.isFetching}>
            <FullCalendar
              ref={calendar}
              plugins={[themePlugin, dayGridPlugin, listPlugin]}
              locale={esLocale}
              initialView={mobile ? "listWeek" : "dayGridMonth"}
              initialDate={initialDate ?? todayInHonduras()}
              timeZone="UTC"
              now={today}
              // Spanish dates come in lowercase ("diciembre de 2026"); these classes capitalize the first letter.
              toolbarTitleClass={styles.title}
              listDayHeaderInnerClass={styles.capitalized}
              headerToolbar={{
                left: "prev,next,hondurasToday",
                center: "title",
                right: "dayGridMonth,listWeek",
              }}
              buttons={{
                hondurasToday: {
                  text: "Hoy",
                  click: () => calendar.current?.getApi().gotoDate(today),
                },
                dayGridMonth: { text: "Mes", hint: "Ver mes" },
                listWeek: { text: "Agenda", hint: "Ver agenda" },
              }}
              height="auto"
              dayMaxEvents={3}
              editable={false}
              eventInteractive
              datesSet={datesSet}
              events={events}
              eventClick={(info) => setSelectedId(info.event.id)}
              eventContent={(info) => {
                const event = info.event.extendedProps.record as CalendarEvent;
                return (
                  <span className={styles.event}>
                    {event.status === "OVERDUE" ? (
                      <IconAlertTriangle size={14} aria-hidden="true" />
                    ) : (
                      <IconCalendar size={14} aria-hidden="true" />
                    )}
                    <span>{info.event.title}</span>
                  </span>
                );
              }}
              noEventsContent="No hay eventos para estas fechas y filtros."
            />
          </Box>
        </Stack>
      </Card>
      <Modal
        opened={Boolean(selected)}
        onClose={() => setSelectedId(null)}
        title={selected?.title ?? "Detalle del evento"}
        centered
      >
        {selected ? (
          <Stack>
            <Group gap="sm" wrap="nowrap">
              <EquipmentCode code={selected.equipmentCode} />
              <Text fw={600}>{selected.equipmentName}</Text>
            </Group>
            {selected.clientName ? (
              <Text>Cliente: {selected.clientName}</Text>
            ) : null}
            {selected.status ? (
              <Badge color={rentalStatuses[selected.status].color}>
                {selected.status === "OVERDUE"
                  ? overdueLabel(selected.overdueDays)
                  : rentalStatuses[selected.status].label}
              </Badge>
            ) : null}
            <Text>Inicio: {formatDate(selected.startDate)}</Text>
            <Text>
              Fin:{" "}
              {selected.endDate
                ? formatDate(selected.endDate)
                : "Hasta registrar devolución"}
            </Text>
            {selected.expectedReturnDate ? (
              <Text>
                Devolución esperada vigente:{" "}
                {formatDate(selected.expectedReturnDate)}
              </Text>
            ) : null}
            {selected.actualReturnDate ? (
              <Text>
                Devolución registrada: {formatDate(selected.actualReturnDate)}
              </Text>
            ) : null}
            {selected.previousReturnDate && selected.newReturnDate ? (
              <Text>
                Extensión: {formatDate(selected.previousReturnDate)} →{" "}
                {formatDate(selected.newReturnDate)}
              </Text>
            ) : null}
            {selected.reason ? (
              <Text
                style={{ whiteSpace: "pre-wrap", overflowWrap: "anywhere" }}
              >
                Motivo: {selected.reason}
              </Text>
            ) : null}
            {selected.rentalId && canViewRentals ? (
              <Button component={Link} href={`/rentals/${selected.rentalId}`}>
                Ver renta e historial
              </Button>
            ) : null}
            {!equipmentId ? (
              <Button
                component={Link}
                href={`/equipment/${selected.equipmentId}/calendar`}
                variant="light"
              >
                Ver calendario de máquina
              </Button>
            ) : null}
          </Stack>
        ) : null}
      </Modal>
    </Stack>
  );
}
