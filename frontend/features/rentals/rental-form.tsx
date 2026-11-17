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
import { expectedReturnFor, pricingTypes, type PricingType, type Rental, type RentalRequest } from './types';

type DraftItem = {
  key: string; equipmentId: string; pricingType: PricingType; unitPrice: number | string;
  quantity: number | string; startDate: string; expectedReturnDate: string;
};
type Values = { clientId: string; items: DraftItem[] };
function blankItem(key: string): DraftItem {
  return { key, equipmentId: '', pricingType: 'DAILY', unitPrice: '', quantity: 1, startDate: '', expectedReturnDate: '' };
}
/** Keeps the return date tied to start + quantity; FIXED rentals keep the date the user picked. */
function withComputedReturn(item: DraftItem): DraftItem {
  if (item.pricingType === 'FIXED') return item;
  return { ...item, expectedReturnDate: expectedReturnFor(item.pricingType, item.startDate, item.quantity) ?? '' };
}
const unitLabels: Record<Exclude<PricingType, 'FIXED'>, [string, string]> = {
  DAILY: ['día', 'días'], WEEKLY: ['semana', 'semanas'], MONTHLY: ['mes', 'meses'],
};

export function RentalForm({ rental }: { rental?: Rental }) {
  const clients = useClientList('');
  const equipment = useEquipmentList();
  const router = useRouter();
  const queryClient = useQueryClient();
  const form = useForm<Values>({
    initialValues: {
      clientId: rental?.clientId ?? '',
      items: rental?.items.map(item => withComputedReturn({ ...item, key: item.id })) ?? [blankItem('initial')],
    },
    validate: {
      clientId: value => value ? null : 'Selecciona un cliente.',
      items: {
        equipmentId: (value, values) => !value ? 'Selecciona una máquina.'
          : values.items.filter(item => item.equipmentId === value).length > 1 ? 'Esta máquina está repetida.' : null,
        unitPrice: value => !/^\d+(\.\d{1,2})?$/.test(String(value)) || Number(value) <= 0 || Number(value) >= 1_000_000_000_000
          ? 'Ingresa una tarifa positiva con hasta dos decimales.' : null,
        quantity: (value, values, path) => {
          const type = values.items[Number(path.split('.')[1])]?.pricingType;
          return !Number.isInteger(Number(value)) || Number(value) < 1 || Number(value) > 1_000_000
            ? 'Ingresa una cantidad entera entre 1 y 1,000,000.' : type === 'FIXED' && Number(value) !== 1 ? 'La modalidad fija requiere cantidad 1.' : null;
        },
        startDate: value => value ? null : 'Selecciona la fecha de inicio.',
        expectedReturnDate: (value, values, path) => {
          const start = values.items[Number(path.split('.')[1])]?.startDate;
          return !value ? 'Selecciona la devolución esperada.' : start && value < start ? 'La devolución no puede ser anterior al inicio.' : null;
        },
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
      notifications.show({ title: 'Borrador guardado', message: saved.clientName, color: 'green', icon: <IconCheck size={18} /> });
      router.push(`/rentals/${saved.id}`);
    },
    onError: error => notifications.show({ title: 'No pudimos guardar la renta', message: error.message, color: 'red' }),
  });
  const lookupError = clients.error ?? equipment.error;
  const loading = clients.isPending || equipment.isPending;
  const selected = new Set(form.values.items.map(item => item.equipmentId));

  function updateItem(index: number, patch: Partial<DraftItem>) {
    const next = withComputedReturn({ ...form.getValues().items[index], ...patch });
    form.setFieldValue(`items.${index}`, next);
    if (next.expectedReturnDate) form.clearFieldError(`items.${index}.expectedReturnDate`);
  }

  function submit(values: Values) {
    if (mutation.isPending || values.items.length === 0) return;
    mutation.reset();
    mutation.mutate({ clientId: values.clientId, items: values.items.map(item => ({
      equipmentId: item.equipmentId, pricingType: item.pricingType, unitPrice: Number(item.unitPrice),
      quantity: Number(item.quantity), startDate: item.startDate, expectedReturnDate: item.expectedReturnDate,
    })) });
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
                <SimpleGrid cols={{ base: 1, sm: 3 }}>
                  <Select label={`Modalidad ${index + 1}`} withAsterisk data={Object.entries(pricingTypes).map(([value, label]) => ({ value, label }))}
                    {...form.getInputProps(`items.${index}.pricingType`)} allowDeselect={false} onChange={value => {
                      updateItem(index, value === 'FIXED'
                        ? { pricingType: 'FIXED', quantity: 1 }
                        : { pricingType: value as PricingType });
                    }} />
                  <NumberInput label={`Tarifa ${index + 1} (L)`} withAsterisk placeholder="0.00" decimalScale={2} allowNegative={false}
                    {...form.getInputProps(`items.${index}.unitPrice`)} />
                  <NumberInput label={`Cantidad ${index + 1}`} withAsterisk description={item.pricingType === 'FIXED' ? 'Periodo completo' : item.pricingType === 'DAILY' ? 'Días acordados' : item.pricingType === 'WEEKLY' ? 'Semanas acordadas' : 'Meses acordados'}
                    allowDecimal={false} allowNegative={false} {...form.getInputProps(`items.${index}.quantity`)}
                    onChange={value => updateItem(index, { quantity: value })} readOnly={item.pricingType === 'FIXED'} />
                </SimpleGrid>
                <SimpleGrid cols={{ base: 1, sm: 2 }}>
                  <TextInput type="date" label={`Inicio ${index + 1}`} withAsterisk {...form.getInputProps(`items.${index}.startDate`)}
                    onChange={event => updateItem(index, { startDate: event.currentTarget.value })} />
                  <TextInput type="date" label={`Devolución esperada ${index + 1}`} withAsterisk min={item.startDate || undefined}
                    {...form.getInputProps(`items.${index}.expectedReturnDate`)}
                    readOnly={item.pricingType !== 'FIXED'}
                    description={item.pricingType === 'FIXED' ? 'Elige la fecha de devolución.'
                      : `Se calcula: inicio + ${item.quantity || 'N'} ${Number(item.quantity) === 1 ? unitLabels[item.pricingType][0] : unitLabels[item.pricingType][1]}.`} />
                </SimpleGrid>
              </Stack>
            </Card>)}
            <Button variant="light" leftSection={<IconPlus size={18} />} disabled={form.values.items.length >= 100} onClick={() => form.insertListItem('items', blankItem(crypto.randomUUID()))}>Agregar máquina</Button>
            <Text size="sm" c="dimmed">El total de cada máquina es la tarifa por la cantidad acordada. En las modalidades Diaria, Semanal y Mensual la devolución esperada se calcula con el inicio y la cantidad; en la Fija eliges ambas fechas. Verás el subtotal al guardar.</Text>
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
