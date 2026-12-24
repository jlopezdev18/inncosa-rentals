"use client";

import { useRef } from "react";
import {
  Alert,
  Box,
  Button,
  Card,
  Group,
  Modal,
  NumberInput,
  Stack,
  Text,
  Textarea,
  TextInput,
  Title,
} from "@mantine/core";
import { useForm } from "@mantine/form";
import { useDisclosure } from "@mantine/hooks";
import { notifications } from "@mantine/notifications";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useAuth } from "@/features/auth/auth-context";
import { reportKeys } from "@/features/reports/queries";
import { ConflictCalendarLinks } from "@/features/calendar/conflict-calendar-links";
import { rentalsApi, RentalApiError } from "./api";
import {
  type RentalItem,
  type RentalStatus,
  type ExtensionRequest,
  formatDate,
  formatMoney,
  formatTimestamp,
} from "./types";

export function RentalExtensions({
  rentalId,
  rentalStatus,
  item,
}: {
  rentalId: string;
  rentalStatus: RentalStatus;
  item: RentalItem;
}) {
  const { can } = useAuth();
  const [opened, { open, close }] = useDisclosure();
  const queryClient = useQueryClient();
  const requestRef = useRef<{ payload: string; requestId: string } | null>(
    null,
  );
  const form = useForm<{
    newReturnDate: string;
    additionalPrice: number | string;
    reason: string;
  }>({
    initialValues: { newReturnDate: "", additionalPrice: "", reason: "" },
    validate: {
      newReturnDate: (value) =>
        !value || value <= item.expectedReturnDate
          ? "Elige una fecha posterior a la devolución vigente."
          : null,
      additionalPrice: (value) =>
        !/^\d+(\.\d{1,2})?$/.test(String(value)) ||
        Number(value) < 0 ||
        Number(value) >= 1e21
          ? "Ingresa un costo válido con hasta dos decimales (puede ser 0)."
          : null,
      reason: (value) =>
        !value.trim()
          ? "Explica la razón de la extensión."
          : value.trim().length > 2000
            ? "Máximo 2000 caracteres."
            : null,
    },
  });
  const mutation = useMutation({
    mutationFn: (values: ExtensionRequest) =>
      rentalsApi.extend(rentalId, item.id, values),
    onSuccess: async () => {
      close();
      form.reset();
      requestRef.current = null;
      notifications.show({
        title: "Extensión guardada",
        message: "La fecha y el saldo se actualizaron.",
        color: "green",
      });
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ["rentals"] }),
        queryClient.invalidateQueries({ queryKey: ["calendar"] }),
        queryClient.invalidateQueries({ queryKey: reportKeys.all }),
      ]);
    },
  });
  const uncertain =
    mutation.isError &&
    mutation.error instanceof RentalApiError &&
    mutation.error.status === 0;
  const eligible =
    ["RESERVED", "ACTIVE", "OVERDUE"].includes(rentalStatus) &&
    ["RESERVED", "ACTIVE", "OVERDUE"].includes(item.status) &&
    !item.actualReturnDate;
  const minimum = new Date(`${item.expectedReturnDate}T00:00:00Z`);
  minimum.setUTCDate(minimum.getUTCDate() + 1);
  return (
    <Stack gap="sm">
      <Group justify="space-between">
        <Title order={3} size="h5">
          Extensiones
        </Title>
        {eligible && can("RENTALS_EDIT") ? (
          <Button
            variant="light"
            size="xs"
            disabled={mutation.isPending}
            onClick={() => {
              mutation.reset();
              open();
            }}
            aria-label={`Extender ${item.equipmentCode}`}
          >
            Extender renta
          </Button>
        ) : null}
      </Group>
      {item.extensions.length === 0 ? (
        <Text size="sm" c="dimmed">
          Sin extensiones.
        </Text>
      ) : (
        item.extensions.map((extension) => (
          <Card withBorder padding="sm" key={extension.id}>
            <Stack gap={4}>
              <Text size="sm" fw={600}>
                {formatDate(extension.previousReturnDate)} →{" "}
                {formatDate(extension.newReturnDate)} ·{" "}
                {formatMoney(extension.additionalPrice)}
              </Text>
              <Text size="sm" style={{ overflowWrap: "anywhere" }}>
                {extension.reason}
              </Text>
              <Text size="xs" c="dimmed">
                {extension.createdBy} · {formatTimestamp(extension.createdAt)}
              </Text>
            </Stack>
          </Card>
        ))
      )}
      <Modal
        opened={opened}
        onClose={() => {
          if (!mutation.isPending && !uncertain) close();
        }}
        title={`Extender ${item.equipmentCode}`}
        centered
        closeOnClickOutside={!mutation.isPending && !uncertain}
        closeOnEscape={!mutation.isPending && !uncertain}
        withCloseButton={!mutation.isPending && !uncertain}
      >
        <form
          onSubmit={(event) =>
            form.onSubmit((values) => {
              if (mutation.isPending) return;
              const payload = {
                ...values,
                additionalPrice: String(values.additionalPrice),
                reason: values.reason.trim(),
              };
              const signature = JSON.stringify(payload);
              if (
                !requestRef.current ||
                requestRef.current.payload !== signature
              )
                requestRef.current = {
                  payload: signature,
                  requestId: crypto.randomUUID(),
                };
              mutation.mutate({
                ...payload,
                requestId: requestRef.current.requestId,
              });
            })(event)
          }
          noValidate
        >
          <Stack>
            <Text>
              Devolución vigente: {formatDate(item.expectedReturnDate)}
            </Text>
            {mutation.isError ? (
              <Alert
                color="red"
                title="No se confirmó la extensión"
                role="alert"
              >
                {uncertain
                  ? "No pudimos confirmar el resultado. Reintenta con los mismos datos; la extensión no se duplicará."
                  : mutation.error.message}
                <ConflictCalendarLinks error={mutation.error} />
              </Alert>
            ) : null}
            <Box
              component="fieldset"
              disabled={mutation.isPending || uncertain}
              m={0}
              p={0}
              style={{ border: 0, minWidth: 0 }}
            >
              <Stack>
                <TextInput
                  type="date"
                  label="Nueva devolución"
                  withAsterisk
                  min={minimum.toISOString().slice(0, 10)}
                  {...form.getInputProps("newReturnDate")}
                />
                <NumberInput
                  label="Costo adicional (L)"
                  withAsterisk
                  decimalScale={2}
                  allowNegative={false}
                  {...form.getInputProps("additionalPrice")}
                />
                <Textarea
                  label="Razón de la extensión"
                  withAsterisk
                  maxLength={2000}
                  {...form.getInputProps("reason")}
                />
              </Stack>
            </Box>
            <Text size="sm" c="dimmed">
              Se validará la disponibilidad de la máquina antes de guardar.
            </Text>
            <Group justify="flex-end">
              <Button
                variant="default"
                onClick={close}
                disabled={mutation.isPending || uncertain}
              >
                Volver
              </Button>
              {uncertain ? (
                <Button
                  type="button"
                  onClick={() => mutation.mutate(mutation.variables!)}
                >
                  Reintentar extensión
                </Button>
              ) : (
                <Button type="submit" loading={mutation.isPending}>
                  Guardar extensión
                </Button>
              )}
            </Group>
          </Stack>
        </form>
      </Modal>
    </Stack>
  );
}
