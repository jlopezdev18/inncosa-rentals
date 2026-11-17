'use client';

import { Alert, Box, Button, Card, Group, NumberInput, Select, SimpleGrid, Stack, Text, TextInput, Title } from '@mantine/core';
import { useForm } from '@mantine/form';
import { notifications } from '@mantine/notifications';
import { IconAlertCircle, IconArrowLeft, IconCheck, IconPlus, IconTrash } from '@tabler/icons-react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { reportKeys } from '@/features/reports/queries';
import { useClientList } from '@/features/clients/queries';
import { useEquipmentList } from '@/features/equipment/queries';
import { rentalsApi } from './api';
import { rentalKeys } from './queries';
import {
  formatMoney, paymentMethods, quantityFor, todayInHonduras,
  type PaymentMethod, type Rental, type RentalRequest,
} from './types';

/** New rentals are counted in days between start and return; the value is the agreed total. */
type DraftItem = {
  key: string; equipmentId: string; agreedPrice: number | string;
  startDate: string; expectedReturnDate: string;
};
type DraftPayment = { key: string; paymentMethod: PaymentMethod; amount: number | string; reference: string };
type Values = { clientId: string; items: DraftItem[]; payments: DraftPayment[] };
function blankItem(key: string): DraftItem {
  return { key, equipmentId: '', agreedPrice: '', startDate: '', expectedReturnDate: '' };
}
function blankPayment(key: string): DraftPayment {
  return { key, paymentMethod: 'CASH', amount: '', reference: '' };
}
const money = (value: number | string) => /^\d+(\.\d{1,2})?$/.test(String(value)) ? Number(value) : 0;
const rentalTotal = (values: Values) => values.items.reduce((sum, item) => sum + money(item.agreedPrice), 0);
const paymentsTotal = (values: Values) => values.payments.reduce((sum, payment) => sum + money(payment.amount), 0);

/** Field label with a small hint to its right instead of below the field. */
function HintLabel({ label, hint, required }: { label: string; hint?: string; required?: boolean }) {
  return <>
    {label}
    {required ? <Text span c="red" ml={4} aria-hidden>*</Text> : null}
    {hint ? <Text span size="xs" c="dimmed" fw={400} ml={8}>{hint}</Text> : null}
  </>;
}


export function RentalForm({ rental }: { rental?: Rental }) {
  const clients = useClientList('');
  const equipment = useEquipmentList();
  const router = useRouter();
  const queryClient = useQueryClient();
  const form = useForm<Values>({
    initialValues: {
      clientId: rental?.clientId ?? '',
      items: rental?.items.map(item => ({
        key: item.id, equipmentId: item.equipmentId, agreedPrice: item.agreedPrice,
        startDate: item.startDate, expectedReturnDate: item.expectedReturnDate,
      })) ?? [blankItem('initial')],
      payments: [],
    },
    validate: {
      clientId: value => value ? null : 'Selecciona un cliente.',
      items: {
        equipmentId: (value, values) => !value ? 'Selecciona una máquina.'
          : values.items.filter(item => item.equipmentId === value).length > 1 ? 'Esta máquina está repetida.' : null,
        agreedPrice: value => !/^\d+(\.\d{1,2})?$/.test(String(value)) || Number(value) <= 0 || Number(value) >= 1_000_000_000_000
          ? 'Ingresa el valor de la renta: positivo y con hasta dos decimales.' : null,
        startDate: value => value ? null : 'Selecciona la fecha de inicio.',
        expectedReturnDate: (value, values, path) => {
          const start = values.items[Number(path.split('.')[1])]?.startDate;
          return !value ? 'Selecciona la devolución esperada.' : start && value < start ? 'La devolución no puede ser anterior al inicio.' : null;
        },
      },
      payments: {
        amount: (value, values) => !/^\d+(\.\d{1,2})?$/.test(String(value)) || Number(value) <= 0
          ? 'Ingresa un importe positivo con hasta dos decimales.'
          : paymentsTotal(values) > rentalTotal(values) + 0.001 ? 'Los pagos superan el valor total de la renta.' : null,
        reference: value => value.trim().length > 200 ? 'Máximo 200 caracteres.' : null,
      },
    },
  });
  const mutation = useMutation({
    mutationFn: (values: RentalRequest) => rental ? rentalsApi.update(rental.id, values) : rentalsApi.create(values),
    onSuccess: async saved => {
      queryClient.setQueryData(rentalKeys.detail(saved.id), saved);
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: rentalKeys.list, refetchType: 'none' }),
        queryClient.invalidateQueries({ queryKey: reportKeys.all }),
      ]);
      notifications.show({
        title: 'Borrador guardado',
        message: saved.payments.length > 0 ? `${saved.clientName} · ${saved.payments.length} pago(s) registrado(s)` : saved.clientName,
        color: 'green', icon: <IconCheck size={18} />,
      });
      router.push(`/rentals/${saved.id}`);
    },
    onError: error => notifications.show({ title: 'No pudimos guardar la renta', message: error.message, color: 'red' }),
  });
  const lookupError = clients.error ?? equipment.error;
  const loading = clients.isPending || equipment.isPending;
  const selected = new Set(form.values.items.map(item => item.equipmentId));
  const total = rentalTotal(form.values);
  const received = form.values.payments.filter(p => p.paymentMethod !== 'CREDIT').reduce((sum, p) => sum + money(p.amount), 0);
  const credit = form.values.payments.filter(p => p.paymentMethod === 'CREDIT').reduce((sum, p) => sum + money(p.amount), 0);

  function submit(values: Values) {
    if (mutation.isPending || values.items.length === 0) return;
    mutation.reset();
    const paymentDate = todayInHonduras();
    mutation.mutate({
      clientId: values.clientId,
      items: values.items.map(item => ({
        equipmentId: item.equipmentId, pricingType: 'DAILY' as const, agreedPrice: Number(item.agreedPrice),
        startDate: item.startDate, expectedReturnDate: item.expectedReturnDate,
      })),
      // Only a new rental carries payments; they are saved together with it or not at all.
      ...(rental ? {} : {
        payments: values.payments.map(payment => ({
          requestId: crypto.randomUUID(), amount: String(payment.amount), paymentMethod: payment.paymentMethod,
          reference: payment.reference.trim(), paymentDate, notes: '',
        })),
      }),
    });
  }

  return <Stack gap="lg" maw={1000} mx="auto">
    <Box><Button component={Link} href={rental ? `/rentals/${rental.id}` : '/rentals'} variant="subtle" size="xs" leftSection={<IconArrowLeft size={16} />} disabled={mutation.isPending}>Volver</Button>
      <Title order={1} size="h2" mt="md">{rental ? 'Editar borrador' : 'Nueva renta'}</Title>
      <Text c="dimmed">Selecciona el cliente y define el acuerdo de cada máquina.</Text>
    </Box>
    {lookupError ? <Alert color="red" title="No pudimos cargar clientes o máquinas" icon={<IconAlertCircle size={18} />} role="alert">
      <Stack><Text size="sm">{lookupError.message}</Text><Button onClick={() => { void clients.refetch(); void equipment.refetch(); }}>Reintentar</Button></Stack>
    </Alert> : loading ? <Text role="status">Cargando clientes y máquinas…</Text> : null}
    {!loading && !lookupError && clients.data?.length === 0 ? <Alert title="Necesitas un cliente" color="blue"><Button component={Link} href="/clients/new">Registrar cliente</Button></Alert> : null}
    {!loading && !lookupError && equipment.data?.length === 0 ? <Alert title="Necesitas una máquina" color="blue"><Button component={Link} href="/equipment/new">Registrar máquina</Button></Alert> : null}
    <form onSubmit={form.onSubmit(submit)} noValidate>
      <Stack gap="lg">
        {mutation.isError ? <Alert color="red" title="No se guardaron los cambios" icon={<IconAlertCircle size={18} />} role="alert">{mutation.error.message}</Alert> : null}
        <Box component="fieldset" disabled={mutation.isPending} m={0} p={0} style={{ border: 0, minWidth: 0 }}>
          <Stack gap="lg">
            <Card withBorder padding="lg"><Select label="Cliente" withAsterisk placeholder="Buscar cliente" searchable
              data={(clients.data ?? []).map(client => ({ value: client.id, label: `${client.name} · ${client.identityNumber}` }))}
              {...form.getInputProps('clientId')} disabled={loading || Boolean(lookupError)} /></Card>
            {form.values.items.map((item, index) => <Card withBorder padding="lg" key={item.key}>
              <Stack>
                <Group justify="space-between"><Title order={2} size="h4">Máquina {index + 1}</Title>
                  <Button variant="subtle" color="red" size="xs" leftSection={<IconTrash size={16} />} disabled={form.values.items.length === 1}
                    aria-label={`Quitar máquina ${index + 1}`} onClick={() => form.removeListItem('items', index)}>Quitar</Button>
                </Group>
                <Select label={`Máquina ${index + 1}`} withAsterisk searchable placeholder="Buscar por nombre o código"
                  data={(equipment.data ?? []).map(machine => ({ value: machine.id, label: `${machine.code} · ${machine.name}`,
                    disabled: machine.status === 'INACTIVE' || machine.status === 'MAINTENANCE' || (selected.has(machine.id) && item.equipmentId !== machine.id),
                  }))} {...form.getInputProps(`items.${index}.equipmentId`)} disabled={loading || Boolean(lookupError)} />
                <SimpleGrid cols={{ base: 1, sm: 2 }}>
                  <TextInput type="date" label={`Inicio ${index + 1}`} withAsterisk {...form.getInputProps(`items.${index}.startDate`)} />
                  <TextInput type="date" min={item.startDate || undefined}
                    label={<HintLabel label={`Devolución esperada ${index + 1}`} required hint="Día en que regresa la máquina" />}
                    {...form.getInputProps(`items.${index}.expectedReturnDate`)} />
                </SimpleGrid>
                <SimpleGrid cols={{ base: 1, sm: 2 }}>
                  <TextInput readOnly variant="filled" label={<HintLabel label={`Cantidad ${index + 1}`} hint="Días según las fechas" />}
                    value={quantityFor('DAILY', item.startDate, item.expectedReturnDate) ?? '—'} />
                  <NumberInput label={`Valor de la renta ${index + 1} (L)`} withAsterisk placeholder="0.00" decimalScale={2} allowNegative={false}
                    thousandSeparator="," {...form.getInputProps(`items.${index}.agreedPrice`)} />
                </SimpleGrid>
              </Stack>
            </Card>)}
            <Button variant="light" leftSection={<IconPlus size={18} />} disabled={form.values.items.length >= 100} onClick={() => form.insertListItem('items', blankItem(crypto.randomUUID()))}>Agregar máquina</Button>
            <Text size="sm" c="dimmed">La cantidad son los días entre el inicio y la devolución (del 17 al 20 son 3 días). El valor de la renta es el total acordado por cada máquina.</Text>
            {rental ? null : <Card withBorder padding="lg">
              <Stack>
                <Group justify="space-between" align="flex-start">
                  <Box>
                    <Title order={2} size="h4">Pago</Title>
                    <Text size="sm" c="dimmed">Registra lo que el cliente paga ahora; puedes combinar métodos. El saldo se cobra después desde el detalle de la renta.</Text>
                  </Box>
                  <Text size="sm" ta="right" style={{ whiteSpace: 'nowrap' }}>Total de la renta<br /><Text span fw={700} size="lg">{formatMoney(total)}</Text></Text>
                </Group>
                {form.values.payments.length === 0 ? <Text size="sm" c="dimmed">Sin pagos todavía: la renta quedará con el total pendiente.</Text> : null}
                {form.values.payments.map((payment, index) => <SimpleGrid key={payment.key} cols={{ base: 1, sm: 4 }} style={{ alignItems: 'end' }}>
                  <Select label={`Método ${index + 1}`} withAsterisk allowDeselect={false}
                    data={Object.entries(paymentMethods).map(([value, label]) => ({ value, label }))}
                    {...form.getInputProps(`payments.${index}.paymentMethod`)} />
                  <NumberInput label={`Importe ${index + 1} (L)`} withAsterisk placeholder="0.00" decimalScale={2} allowNegative={false}
                    thousandSeparator="," {...form.getInputProps(`payments.${index}.amount`)} />
                  <TextInput label={<HintLabel label={`Referencia ${index + 1}`} hint="Opcional" />} maxLength={200}
                    placeholder={payment.paymentMethod === 'CREDIT' ? 'Ej. pagará con tarjeta' : 'N.º de recibo o transacción'}
                    {...form.getInputProps(`payments.${index}.reference`)} />
                  <Button variant="subtle" color="red" leftSection={<IconTrash size={16} />} aria-label={`Quitar pago ${index + 1}`}
                    onClick={() => form.removeListItem('payments', index)}>Quitar</Button>
                </SimpleGrid>)}
                {form.values.payments.some(p => p.paymentMethod === 'CREDIT') ? <Alert color="blue">
                  El crédito queda pendiente de cobro y no suma al dinero recibido. Cuando el cliente pague, registra ese pago desde el detalle de la renta.
                </Alert> : null}
                <Group justify="space-between">
                  <Button variant="light" leftSection={<IconPlus size={18} />} disabled={form.values.payments.length >= 20}
                    onClick={() => form.insertListItem('payments', { ...blankPayment(crypto.randomUUID()), amount: Math.max(total - received - credit, 0) || '' })}>
                    Agregar forma de pago
                  </Button>
                  <Group gap="lg">
                    <Text size="sm">Pagado: <Text span fw={600}>{formatMoney(received)}</Text></Text>
                    {credit > 0 ? <Text size="sm">Crédito: <Text span fw={600}>{formatMoney(credit)}</Text></Text> : null}
                    <Text size="sm">Saldo pendiente: <Text span fw={700} c={total - received > 0 ? 'orange' : 'green'}>{formatMoney(Math.max(total - received, 0))}</Text></Text>
                  </Group>
                </Group>
              </Stack>
            </Card>}
          </Stack>
        </Box>
        <Group justify="flex-end">
          <Button component={Link} href={rental ? `/rentals/${rental.id}` : '/rentals'} variant="default" disabled={mutation.isPending}>Cancelar</Button>
          <Button type="submit" loading={mutation.isPending} disabled={loading || Boolean(lookupError) || !clients.data?.length || !equipment.data?.length}>Guardar borrador</Button>
        </Group>
      </Stack>
    </form>
  </Stack>;
}
