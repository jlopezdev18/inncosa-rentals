"use client";

import {
  Alert,
  Box,
  Button,
  Card,
  Group,
  Modal,
  SimpleGrid,
  Skeleton,
  Stack,
  Text,
  Title,
} from "@mantine/core";
import { useDisclosure } from "@mantine/hooks";
import { notifications } from "@mantine/notifications";
import { IconAlertCircle, IconArrowLeft, IconCheck } from "@tabler/icons-react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";
import { reportKeys } from "@/features/reports/queries";
import { calendarKeys } from "@/features/calendar/queries";
import { ConflictCalendarLinks } from "@/features/calendar/conflict-calendar-links";
import { RentalItemPhotos } from "@/features/photos/rental-item-photos";
import { rentalsApi, RentalApiError } from "./api";
import { rentalKeys, useRental } from "./queries";
import { RentalForm } from "./rental-form";
import { RentalStatusBadge } from "./rental-status-badge";
import { FinancialStatusBadge } from "./financial-status-badge";
import { RentalPayments } from "./rental-payments";
import { RentalExtensions } from "./rental-extensions";
import { formatDate, formatMoney, formatQuantity, pricingTypes } from "./types";

export function RentalDetail({
  id,
  editing = false,
}: {
  id: string;
  editing?: boolean;
}) {
  const query = useRental(id);
  const queryClient = useQueryClient();
  const [opened, { open, close }] = useDisclosure();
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
    rental.status === "DRAFT" &&
    !rental.payments.some((payment) => payment.status === "RECORDED");
  if (editing && editable)
    return <RentalForm key={rental.id} rental={rental} />;
  return (
    <Stack gap="lg" maw={1000} mx="auto">
      <Box>
        <Button
          component={Link}
          href="/rentals"
          variant="subtle"
          leftSection={<IconArrowLeft size={16} />}
          disabled={confirmation.isPending}
        >
          Volver a rentas
        </Button>
        <Group justify="space-between" mt="md">
          <Title order={1} size="h2">
            Renta de {rental.clientName}
          </Title>
          <RentalStatusBadge status={rental.status} />
        </Group>
        <Text size="xs" c="dimmed">
          Referencia: {rental.id}
        </Text>
      </Box>
      {editing ? (
        <Alert color="blue" title="El acuerdo está protegido">
          Puedes consultar la renta. Para editar un borrador, primero anula sus
          pagos registrados.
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
      <Card withBorder padding="lg">
        <Stack>
          <Group justify="space-between">
            <Text fw={600}>{rental.items.length} máquinas</Text>
            <FinancialStatusBadge status={rental.financialStatus} />
          </Group>
          <SimpleGrid cols={{ base: 1, sm: 3 }}>
            <Box>
              <Text size="sm" c="dimmed">
                Subtotal de renta
              </Text>
              <Text>{formatMoney(rental.rentalSubtotal)}</Text>
            </Box>
            <Box>
              <Text size="sm" c="dimmed">
                Extensiones
              </Text>
              <Text>{formatMoney(rental.extensionTotal)}</Text>
            </Box>
            <Box>
              <Text size="sm" c="dimmed">
                Total
              </Text>
              <Text fw={700}>{formatMoney(rental.grandTotal)}</Text>
            </Box>
            <Box>
              <Text size="sm" c="dimmed">
                Pagos recibidos
              </Text>
              <Text fw={600}>{formatMoney(rental.totalPaid)}</Text>
            </Box>
            <Box>
              <Text size="sm" c="dimmed">
                Saldo pendiente
              </Text>
              <Text fw={700} size="xl">
                {formatMoney(rental.pendingBalance)}
              </Text>
            </Box>
          </SimpleGrid>
        </Stack>
      </Card>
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
            <Group justify="space-between">
              <Title order={2} size="h4">
                {item.equipmentCode} · {item.equipmentName}
              </Title>
              <RentalStatusBadge status={item.status} />
            </Group>
            <SimpleGrid cols={{ base: 1, sm: 2 }}>
              <Box>
                <Text size="sm" c="dimmed">
                  Duración
                </Text>
                <Text>
                  {formatQuantity(item.pricingType, item.quantity)}
                  {item.pricingType !== "DAILY" ? ` · ${pricingTypes[item.pricingType]}` : ""}
                </Text>
              </Box>
              <Box>
                <Text size="sm" c="dimmed">
                  Total acordado
                </Text>
                <Text fw={700}>{formatMoney(item.agreedPrice)}</Text>
              </Box>
              <Box>
                <Text size="sm" c="dimmed">
                  Inicio
                </Text>
                <Text>{formatDate(item.startDate)}</Text>
              </Box>
              <Box>
                <Text size="sm" c="dimmed">
                  Devolución esperada
                </Text>
                <Text>{formatDate(item.expectedReturnDate)}</Text>
              </Box>
            </SimpleGrid>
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
      {rental.status === "DRAFT" ? (
        <Group justify="flex-end">
          {editable ? (
            <Button
              component={Link}
              href={`/rentals/${id}/edit`}
              variant="default"
              disabled={confirmation.isPending}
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
          >
            Confirmar renta
          </Button>
        </Group>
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
            {rental.clientName}, por {formatMoney(rental.subtotal)}. El acuerdo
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
              onClick={() => {
                if (!confirmation.isPending) confirmation.mutate();
              }}
            >
              Confirmar reserva
            </Button>
          </Group>
        </Stack>
      </Modal>
    </Stack>
  );
}
