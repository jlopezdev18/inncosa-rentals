"use client";

import {
  Alert,
  Box,
  Button,
  Card,
  Group,
  Modal,
  Skeleton,
  Stack,
  Text,
  Textarea,
  Title,
} from "@mantine/core";
import { useDisclosure } from "@mantine/hooks";
import { notifications } from "@mantine/notifications";
import { IconAlertCircle, IconArrowLeft, IconBan, IconCheck } from "@tabler/icons-react";
import { useState } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { useAuth } from "@/features/auth/auth-context";
import { reportKeys } from "@/features/reports/queries";
import { calendarKeys } from "@/features/calendar/queries";
import { ConflictCalendarLinks } from "@/features/calendar/conflict-calendar-links";
import { RentalItemPhotos } from "@/features/photos/rental-item-photos";
import { EquipmentCode } from "@/features/equipment/equipment-code";
import { rentalsApi, RentalApiError } from "./api";
import { AvailabilityConflicts } from "./availability-conflicts";
import { rentalKeys, useRental, useRentalAvailability } from "./queries";
import { RentalForm } from "./rental-form";
import { RentalStatusBadge } from "./rental-status-badge";
import { FinancialStatusBadge } from "./financial-status-badge";
import { RentalPayments } from "./rental-payments";
import { RentalExtensions } from "./rental-extensions";
import { formatDate, formatMoney, formatQuantity, formatTimestamp, pricingTypes } from "./types";
import styles from "./rental-detail.module.css";

export function RentalDetail({
  id,
  editing = false,
}: {
  id: string;
  editing?: boolean;
}) {
  const { can } = useAuth();
  const query = useRental(id);
  // Only a draft can still be reserved; check its machines with the same rule as confirming.
  const availability = useRentalAvailability(
    query.data?.status === "DRAFT"
      ? query.data.items.map((item) => ({
          equipmentId: item.equipmentId,
          startDate: item.startDate,
          expectedReturnDate: item.expectedReturnDate,
        }))
      : [],
  );
  const queryClient = useQueryClient();
  const [opened, { open, close }] = useDisclosure();
  const [cancelOpened, cancelDialog] = useDisclosure();
  const [cancelReason, setCancelReason] = useState("");
  const confirmation = useMutation({
    mutationFn: () => rentalsApi.confirm(id),
    onSuccess: async (saved) => {
      queryClient.setQueryData(rentalKeys.detail(id), saved);
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: rentalKeys.list, refetchType: "none" }),
        queryClient.invalidateQueries({ queryKey: reportKeys.all }),
        queryClient.invalidateQueries({ queryKey: calendarKeys.all }),
      ]);
      close();
      notifications.show({
        title: "Renta reservada",
        message: saved.clientName,
        color: "green",
        icon: <IconCheck size={18} />,
      });
    },
    onError: (error) =>
      notifications.show({
        title: "No pudimos confirmar la renta",
        message: error.message,
        color: "red",
      }),
  });
  const cancellation = useMutation({
    mutationFn: () => rentalsApi.cancel(id, cancelReason.trim()),
    onSuccess: async (saved) => {
      queryClient.setQueryData(rentalKeys.detail(id), saved);
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: rentalKeys.list, refetchType: "none" }),
        queryClient.invalidateQueries({ queryKey: reportKeys.all }),
        queryClient.invalidateQueries({ queryKey: calendarKeys.all }),
      ]);
      cancelDialog.close();
      setCancelReason("");
      notifications.show({
        title: "Renta cancelada",
        message: "Las máquinas quedaron libres en esas fechas.",
        color: "green",
        icon: <IconCheck size={18} />,
      });
    },
  });
  const busy = confirmation.isPending || cancellation.isPending;
  if (query.isPending)
    return (
      <Stack role="status" aria-label="Cargando renta">
        <Skeleton height={100} />
        <Skeleton height={180} />
      </Stack>
    );
  if (query.isError) {
    const missing =
      query.error instanceof RentalApiError && query.error.status === 404;
    return (
      <Stack>
        <Alert
          title={missing ? "Renta no encontrada" : "No pudimos cargar la renta"}
          color="red"
          role="alert"
          icon={<IconAlertCircle size={18} />}
        >
          {query.error.message}
        </Alert>
        <Button component={Link} href="/rentals" variant="default">
          Volver a rentas
        </Button>
        {!missing ? (
          <Button
            onClick={() => void query.refetch()}
            loading={query.isFetching}
          >
            Reintentar
          </Button>
        ) : null}
      </Stack>
    );
  }
  const rental = query.data;
  const editable =
    can("RENTALS_EDIT") &&
    rental.status === "DRAFT" &&
    !rental.payments.some((payment) => payment.status === "RECORDED");
  if (editing && editable)
    return <RentalForm key={rental.id} rental={rental} />;
  const shortReference = rental.id.replace(/-/g, "").slice(0, 8).toUpperCase();
  const hasActions = rental.status === "DRAFT" && (can("RENTALS_CREATE") || can("RENTALS_EDIT"));
  // Once a machine has gone out the rental ends with its return, not a cancellation; the API enforces it too.
  const cancellable = (rental.status === "DRAFT" || rental.status === "RESERVED") && can("RENTALS_CANCEL");
  const cancelledPaid = rental.status === "CANCELLED" && rental.totalPaid > 0;
  const conflicts = hasActions ? (availability.data ?? []) : [];
  const occupied = conflicts.length > 0;
  return (
    <Stack gap="lg" maw={1000} mx="auto">
      <Box>
        <Button
          component={Link}
          href="/rentals"
          variant="subtle"
          leftSection={<IconArrowLeft size={16} />}
          disabled={busy}
          px={0}
        >
          Rentas
        </Button>
        <Group justify="space-between" align="flex-start" mt="xs" wrap="nowrap">
          <Title order={1} size="h2" className={styles.title}>
            {rental.clientName}
          </Title>
          <RentalStatusBadge status={rental.status} />
        </Group>
        <Text size="sm" c="dimmed">
          Renta {shortReference}, {rental.items.length}{" "}
          {rental.items.length === 1 ? "máquina" : "máquinas"}
        </Text>
      </Box>
      {editing ? (
        <Alert color="blue" title="El acuerdo está protegido">
          Puedes consultar la renta. Para editar un borrador, primero anula sus
          pagos registrados.
        </Alert>
      ) : null}
      {rental.status === "CANCELLED" ? (
        <Alert color="gray" title="Renta cancelada" icon={<IconBan size={18} />}>
          <Stack gap={4}>
            {rental.cancellationReason ? <Text size="sm">{rental.cancellationReason}</Text> : null}
            {rental.cancelledAt ? (
              <Text size="xs" c="dimmed">
                {rental.cancelledBy} · {formatTimestamp(rental.cancelledAt)}
              </Text>
            ) : null}
            {cancelledPaid ? (
              <Text size="sm">
                Se recibieron {formatMoney(rental.totalPaid)} y los pagos se conservan. Si devolviste el dinero,
                el superadmin puede anularlos.
              </Text>
            ) : null}
          </Stack>
        </Alert>
      ) : null}
      {confirmation.isError ? (
        <Alert
          color="red"
          title="No se confirmó la renta"
          role="alert"
          icon={<IconAlertCircle size={18} />}
        >
          {confirmation.error.message}
        </Alert>
      ) : null}
      <section className={styles.money} aria-label="Resumen de pagos">
        {rental.status !== "CANCELLED" ? (
          // A cancelled rental owes nothing, so its balance is not shown.
          <Box className={styles.balance}>
            <Group gap="sm" justify="space-between" wrap="nowrap">
              <Text size="sm" c="dimmed">Saldo pendiente</Text>
              <FinancialStatusBadge status={rental.financialStatus} />
            </Group>
            <Text className={`${styles.balanceAmount} money`}>
              {formatMoney(rental.pendingBalance)}
            </Text>
          </Box>
        ) : null}
        <dl className={styles.breakdown}>
          <div><dt>Renta</dt><dd className="money">{formatMoney(rental.rentalSubtotal)}</dd></div>
          {rental.extensionTotal > 0 ? (
            <div><dt>Extensiones</dt><dd className="money">{formatMoney(rental.extensionTotal)}</dd></div>
          ) : null}
          <div className={styles.strong}><dt>Total</dt><dd className="money">{formatMoney(rental.grandTotal)}</dd></div>
          <div><dt>Pagado</dt><dd className="money">{formatMoney(rental.totalPaid)}</dd></div>
        </dl>
      </section>
      {rental.status === "DRAFT" && !editable ? (
        <Alert color="blue">
          Este borrador tiene pagos registrados. El acuerdo se conserva para
          proteger el saldo; puedes confirmarlo o anular los pagos para
          editarlo.
        </Alert>
      ) : null}
      {rental.items.map((item) => (
        <Card withBorder padding="lg" key={item.id}>
          <Stack>
            <Box className={styles.itemTitle}>
              <Group justify="space-between" align="center" wrap="nowrap" mb={6}>
                <EquipmentCode code={item.equipmentCode} size="lg" />
                <RentalStatusBadge status={item.status} />
              </Group>
              <Title order={2} size="h4">{item.equipmentName}</Title>
            </Box>
            <dl className={styles.facts}>
              <div><dt>Inicio</dt><dd>{formatDate(item.startDate)}</dd></div>
              <div><dt>Devolución esperada</dt><dd>{formatDate(item.expectedReturnDate)}</dd></div>
              <div>
                <dt>Duración</dt>
                <dd>
                  {formatQuantity(item.pricingType, item.quantity)}
                  {item.pricingType !== "DAILY" ? `, tarifa ${pricingTypes[item.pricingType].toLocaleLowerCase("es")}` : ""}
                </dd>
              </div>
              <div><dt>Total acordado</dt><dd className="money"><strong>{formatMoney(item.agreedPrice)}</strong></dd></div>
            </dl>
            <RentalExtensions
              rentalId={id}
              rentalStatus={rental.status}
              item={item}
            />
            <RentalItemPhotos context={{ rentalId: id, rentalItemId: item.id }} status={rental.status} />
          </Stack>
        </Card>
      ))}
      <RentalPayments rental={rental} />
      <AvailabilityConflicts
        conflicts={conflicts}
        title="No se puede confirmar la reserva"
      />
      {cancellable ? (
        <Group justify="center">
          <Button
            variant="subtle"
            color="red"
            leftSection={<IconBan size={16} />}
            disabled={busy}
            onClick={() => {
              cancellation.reset();
              setCancelReason("");
              cancelDialog.open();
            }}
          >
            {rental.status === "DRAFT" ? "Cancelar borrador" : "Cancelar reserva"}
          </Button>
        </Group>
      ) : null}
      {hasActions ? (
        <div className={styles.actionBar}>
          {editable ? (
            <Button
              component={Link}
              href={`/rentals/${id}/edit`}
              variant="default"
              disabled={busy}
            >
              Editar borrador
            </Button>
          ) : null}
          <Button
            onClick={() => {
              confirmation.reset();
              open();
            }}
            loading={confirmation.isPending}
            disabled={occupied || cancellation.isPending}
            title={occupied ? "Hay máquinas ocupadas en esas fechas" : undefined}
          >
            Confirmar reserva
          </Button>
        </div>
      ) : null}
      <Modal
        opened={opened}
        onClose={() => {
          if (!confirmation.isPending) close();
        }}
        title="Confirmar reserva"
        centered
        closeOnClickOutside={!confirmation.isPending}
        closeOnEscape={!confirmation.isPending}
        withCloseButton={!confirmation.isPending}
      >
        <Stack>
          <Text>
            Se reservarán {rental.items.length} máquinas para{" "}
            {rental.clientName}, por {formatMoney(rental.grandTotal)}. El acuerdo
            quedará guardado y ya no podrás editar este borrador.
          </Text>
          {confirmation.isError ? (
            <Alert color="red" role="alert">
              {confirmation.error.message}
              <ConflictCalendarLinks error={confirmation.error} />
            </Alert>
          ) : null}
          <Group justify="flex-end">
            <Button
              variant="default"
              onClick={close}
              disabled={confirmation.isPending}
            >
              Volver
            </Button>
            <Button
              loading={confirmation.isPending}
              disabled={occupied}
              onClick={() => {
                if (!confirmation.isPending && !occupied) confirmation.mutate();
              }}
            >
              Confirmar reserva
            </Button>
          </Group>
        </Stack>
      </Modal>
      <Modal
        opened={cancelOpened}
        onClose={() => {
          if (!cancellation.isPending) cancelDialog.close();
        }}
        title={rental.status === "DRAFT" ? "Cancelar borrador" : "Cancelar reserva"}
        centered
        closeOnClickOutside={!cancellation.isPending}
        closeOnEscape={!cancellation.isPending}
        withCloseButton={!cancellation.isPending}
      >
        <form
          onSubmit={(event) => {
            event.preventDefault();
            if (cancelReason.trim() && !cancellation.isPending) cancellation.mutate();
          }}
        >
          <Stack>
            <Text>
              {rental.items.length === 1 ? "La máquina quedará libre" : `Las ${rental.items.length} máquinas quedarán libres`}{" "}
              en esas fechas y la renta ya no se podrá editar, confirmar ni cobrar. Se conservará en el historial.
            </Text>
            {rental.totalPaid > 0 ? (
              <Alert color="yellow">
                Esta renta tiene {formatMoney(rental.totalPaid)} en pagos recibidos. Se conservarán; si devuelves
                el dinero, el superadmin puede anularlos después.
              </Alert>
            ) : null}
            {cancellation.isError ? (
              <Alert color="red" role="alert">
                {cancellation.error.message}
              </Alert>
            ) : null}
            <Textarea
              label="Motivo de la cancelación"
              withAsterisk
              required
              autosize
              minRows={2}
              maxLength={2000}
              value={cancelReason}
              onChange={(event) => setCancelReason(event.currentTarget.value)}
              disabled={cancellation.isPending}
            />
            <Group justify="flex-end">
              <Button variant="default" onClick={cancelDialog.close} disabled={cancellation.isPending}>
                Volver
              </Button>
              <Button
                color="red"
                type="submit"
                loading={cancellation.isPending}
                disabled={!cancelReason.trim()}
              >
                {rental.status === "DRAFT" ? "Cancelar borrador" : "Cancelar reserva"}
              </Button>
            </Group>
          </Stack>
        </form>
      </Modal>
    </Stack>
  );
}
