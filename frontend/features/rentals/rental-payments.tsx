"use client";

import { useRef, useState } from "react";
import {
  Alert,
  Badge,
  Box,
  Button,
  Card,
  Group,
  Modal,
  NumberInput,
  Select,
  SimpleGrid,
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
import { rentalsApi, RentalApiError } from "./api";
import {
  type Rental,
  type Payment,
  type PaymentMethod,
  type PaymentRequest,
  formatDate,
  formatMoney,
  formatTimestamp,
  paymentMethods,
  todayInHonduras,
} from "./types";

type Values = {
  amount: number | string;
  paymentMethod: PaymentMethod;
  paymentDate: string;
  reference: string;
  notes: string;
};

export function RentalPayments({ rental }: { rental: Rental }) {
  const queryClient = useQueryClient();
  const { can } = useAuth();
  const [opened, { open, close }] = useDisclosure();
  const [voiding, setVoiding] = useState<Payment | null>(null);
  const [reason, setReason] = useState("");
  const requestRef = useRef<{ payload: string; requestId: string } | null>(
    null,
  );
  const form = useForm<Values>({
    initialValues: {
      amount: "",
      paymentMethod: "CASH",
      paymentDate: "",
      reference: "",
      notes: "",
    },
    validate: {
      amount: (value) =>
        !/^\d+(\.\d{1,2})?$/.test(String(value)) || Number(value) <= 0
          ? "Ingresa un importe positivo con hasta dos decimales."
          : Number(value) > rental.pendingBalance
            ? "El importe supera el saldo pendiente."
            : null,
      paymentDate: (value) => (value ? null : "Selecciona la fecha del pago."),
      reference: (value) =>
        value.trim().length > 200 ? "Máximo 200 caracteres." : null,
      notes: (value) =>
        value.trim().length > 2000 ? "Máximo 2000 caracteres." : null,
    },
  });
  async function refresh() {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ["rentals"] }),
      queryClient.invalidateQueries({ queryKey: reportKeys.all }),
    ]);
  }
  const payment = useMutation({
    mutationFn: (values: PaymentRequest) => rentalsApi.pay(rental.id, values),
    onSuccess: async () => {
      close();
      form.reset();
      requestRef.current = null;
      notifications.show({
        title: "Registro guardado",
        message: "El saldo se actualizó.",
        color: "green",
      });
      await refresh();
    },
  });
  const cancellation = useMutation({
    mutationFn: () =>
      rentalsApi.voidPayment(rental.id, voiding!.id, reason.trim()),
    onSuccess: async () => {
      setVoiding(null);
      setReason("");
      notifications.show({
        title: "Pago anulado",
        message: "La razón y el registro original quedaron guardados.",
        color: "green",
      });
      await refresh();
    },
  });
  const uncertain =
    payment.isError &&
    payment.error instanceof RentalApiError &&
    payment.error.status === 0;
  function submit(values: Values) {
    if (payment.isPending) return;
    const payload = {
      ...values,
      amount: String(values.amount),
      reference: values.reference.trim(),
      notes: values.notes.trim(),
    };
    const signature = JSON.stringify(payload);
    if (!requestRef.current || requestRef.current.payload !== signature)
      requestRef.current = {
        payload: signature,
        requestId: crypto.randomUUID(),
      };
    payment.mutate({ ...payload, requestId: requestRef.current.requestId });
  }
  return (
    <Card withBorder padding="lg">
      <Stack>
        <Group justify="space-between">
          <Title order={2} size="h4">
            Pagos e historial
          </Title>
          {can("PAYMENTS_REGISTER") ? <Button
            onClick={() => {
              payment.reset();
              form.setFieldValue("paymentDate", todayInHonduras());
              open();
            }}
            disabled={
              payment.isPending ||
              cancellation.isPending ||
              rental.status === "CANCELLED" ||
              rental.pendingBalance <= 0
            }
          >
            Registrar pago
          </Button> : null}
        </Group>
        {rental.payments.length === 0 ? (
          <Text c="dimmed">Todavía no hay pagos registrados.</Text>
        ) : (
          rental.payments.map((record) => (
            <Card key={record.id} withBorder padding="md">
              <Stack gap="xs">
                <Group justify="space-between">
                  <Text fw={600}>
                    {formatMoney(record.amount)} ·{" "}
                    {paymentMethods[record.paymentMethod]}
                  </Text>
                  <Badge color={record.status === "VOIDED" ? "red" : "teal"}>
                    {record.status === "VOIDED"
                      ? "Anulado"
                      : record.paymentMethod === "CREDIT"
                        ? "Pendiente de cobro"
                        : "Recibido"}
                  </Badge>
                </Group>
                <Text size="sm">
                  Fecha: {formatDate(record.paymentDate)}
                  {record.reference ? ` · Referencia: ${record.reference}` : ""}
                </Text>
                {record.notes ? (
                  <Text size="sm" style={{ overflowWrap: "anywhere" }}>
                    {record.notes}
                  </Text>
                ) : null}
                <Text size="xs" c="dimmed">
                  Registrado por {record.createdBy} ·{" "}
                  {formatTimestamp(record.createdAt)}
                </Text>
                {record.status === "VOIDED" ? (
                  <Alert color="red" title="Razón de anulación">
                    {record.voidReason}
                    <Text size="xs">
                      {record.voidedBy} · {formatTimestamp(record.voidedAt!)}
                    </Text>
                  </Alert>
                ) : can("PAYMENTS_VOID") ? (
                  // Only the superadmin may void a payment; the API enforces it too.
                  <Group justify="flex-end">
                    <Button
                      size="xs"
                      variant="subtle"
                      color="red"
                      disabled={payment.isPending || cancellation.isPending}
                      onClick={() => {
                        cancellation.reset();
                        setReason("");
                        setVoiding(record);
                      }}
                    >
                      Anular registro
                    </Button>
                  </Group>
                ) : null}
              </Stack>
            </Card>
          ))
        )}
        <Modal
          opened={opened}
          onClose={() => {
            if (!payment.isPending && !uncertain) close();
          }}
          title="Registrar pago"
          centered
          closeOnClickOutside={!payment.isPending && !uncertain}
          closeOnEscape={!payment.isPending && !uncertain}
          withCloseButton={!payment.isPending && !uncertain}
        >
          <form onSubmit={(event) => form.onSubmit(submit)(event)} noValidate>
            <Stack>
              <Text>Saldo pendiente: {formatMoney(rental.pendingBalance)}</Text>
              {payment.isError ? (
                <Alert color="red" role="alert">
                  {uncertain
                    ? "No pudimos confirmar el resultado. Reintenta con los mismos datos; el registro no se duplicará."
                    : payment.error.message}
                </Alert>
              ) : null}
              <Box
                component="fieldset"
                disabled={payment.isPending || uncertain}
                m={0}
                p={0}
                style={{ border: 0, minWidth: 0 }}
              >
                <Stack>
                  <SimpleGrid cols={{ base: 1, sm: 2 }}>
                    <NumberInput
                      label="Importe (L)"
                      withAsterisk
                      decimalScale={2}
                      allowNegative={false}
                      {...form.getInputProps("amount")}
                    />
                    <Select
                      label="Método"
                      withAsterisk
                      allowDeselect={false}
                      data={Object.entries(paymentMethods).map(
                        ([value, label]) => ({ value, label }),
                      )}
                      {...form.getInputProps("paymentMethod")}
                    />
                  </SimpleGrid>
                  {form.values.paymentMethod === "CREDIT" ? (
                    <Alert color="blue">
                      El crédito queda pendiente de cobro y no suma al dinero
                      recibido. Registra un pago cuando recibas el dinero.
                    </Alert>
                  ) : null}
                  <TextInput
                    type="date"
                    label="Fecha del pago"
                    withAsterisk
                    {...form.getInputProps("paymentDate")}
                  />
                  <TextInput
                    label="Referencia"
                    maxLength={200}
                    {...form.getInputProps("reference")}
                  />
                  <Textarea
                    label="Notas del pago"
                    maxLength={2000}
                    {...form.getInputProps("notes")}
                  />
                </Stack>
              </Box>
              <Group justify="flex-end">
                <Button
                  variant="default"
                  onClick={close}
                  disabled={payment.isPending || uncertain}
                >
                  Volver
                </Button>
                {uncertain ? (
                  <Button
                    type="button"
                    onClick={() => payment.mutate(payment.variables!)}
                  >
                    Reintentar registro
                  </Button>
                ) : (
                  <Button type="submit" loading={payment.isPending}>
                    Guardar pago
                  </Button>
                )}
              </Group>
            </Stack>
          </form>
        </Modal>
        <Modal
          opened={voiding !== null}
          onClose={() => {
            if (!cancellation.isPending) setVoiding(null);
          }}
          title="Anular registro"
          centered
          closeOnClickOutside={!cancellation.isPending}
          closeOnEscape={!cancellation.isPending}
          withCloseButton={!cancellation.isPending}
        >
          <form
            onSubmit={(event) => {
              event.preventDefault();
              if (reason.trim() && !cancellation.isPending)
                cancellation.mutate();
            }}
          >
            <Stack>
              <Text>
                Se anulará {voiding ? formatMoney(voiding.amount) : ""}. El
                registro se conservará en el historial y el saldo se
                recalculará.
              </Text>
              {cancellation.isError ? (
                <Alert color="red" role="alert">
                  {cancellation.error.message}
                </Alert>
              ) : null}
              <Textarea
                label="Razón de anulación"
                withAsterisk
                required
                maxLength={2000}
                value={reason}
                onChange={(event) => setReason(event.currentTarget.value)}
                disabled={cancellation.isPending}
              />
              <Group justify="flex-end">
                <Button
                  variant="default"
                  onClick={() => setVoiding(null)}
                  disabled={cancellation.isPending}
                >
                  Volver
                </Button>
                <Button
                  color="red"
                  type="submit"
                  loading={cancellation.isPending}
                  disabled={!reason.trim()}
                >
                  Confirmar anulación
                </Button>
              </Group>
            </Stack>
          </form>
        </Modal>
      </Stack>
    </Card>
  );
}
