# Components

Stack: Next.js 16 (App Router) + React 19, Mantine v9 (@mantine/core) as the component library, CSS Modules + Mantine theme (no Tailwind), @tabler/icons-react icons, FullCalendar. Shared primitives come from Mantine (Button, Card, Badge, Table, Modal, SegmentedControl, Menu, ActionIcon, Alert, TextInput, Switch, Checkbox). Custom shared components below.

### `frontend/features/equipment/equipment-code.tsx`

```tsx
import styles from './equipment-code.module.css';

/** A machine's code shown as its inventory plate, the same everywhere a machine appears. */
export function EquipmentCode({ code, size = 'md' }: { code: string; size?: 'sm' | 'md' | 'lg' }) {
  const sizeClass = size === 'md' ? '' : ` ${styles[size]}`;
  return <span className={`${styles.plate}${sizeClass}`}>{code}</span>;
}

```

### `frontend/features/equipment/equipment-code.module.css`

```css
/* Asset tag: the riveted plate a machine carries in the yard. */
.plate {
  align-items: center;
  background: #f7f7f5;
  border: 1px solid var(--app-ink);
  border-radius: 3px;
  box-shadow: inset 0 0 0 2px #f7f7f5, inset 0 0 0 3px rgba(35, 39, 43, 0.18);
  color: var(--app-ink);
  display: inline-flex;
  flex-shrink: 0;
  font-family: var(--font-barlow-condensed), sans-serif;
  font-size: 0.875rem;
  font-variant-numeric: tabular-nums lining-nums;
  font-weight: 700;
  gap: 6px;
  letter-spacing: 0.04em;
  line-height: 1;
  padding: 4px 7px;
  white-space: nowrap;
}

.plate::before,
.plate::after {
  background: rgba(35, 39, 43, 0.45);
  border-radius: 50%;
  content: '';
  height: 3px;
  width: 3px;
}

.lg {
  font-size: 1.0625rem;
  padding: 6px 9px;
}

.sm {
  font-size: 0.75rem;
  gap: 4px;
  padding: 3px 5px;
}

```

### `frontend/features/equipment/equipment-status-badge.tsx`

```tsx
import { Badge } from '@mantine/core';

import { equipmentStatuses, type EquipmentStatus } from './types';

export function EquipmentStatusBadge({ status }: { status: EquipmentStatus }) {
  const { label, color } = equipmentStatuses[status];
  return <Badge variant="dot" color={color} size="md" tt="none">{label}</Badge>;
}

```

### `frontend/features/rentals/rental-status-badge.tsx`

```tsx
import { Badge } from '@mantine/core';
import { rentalStatuses, type RentalStatus } from './types';

/** Overdue is filled so it stands out from every other state. */
export function RentalStatusBadge({ status }: Readonly<{ status: RentalStatus }>) {
  const info = rentalStatuses[status];
  return <Badge color={info.color} variant={status === 'OVERDUE' ? 'filled' : 'light'}>{info.label}</Badge>;
}

```

### `frontend/features/rentals/financial-status-badge.tsx`

```tsx
import { Badge } from '@mantine/core';
import { financialStatuses, type FinancialStatus } from './types';

export function FinancialStatusBadge({ status }: { status: FinancialStatus }) {
  const { label, color } = financialStatuses[status];
  return <Badge color={color} variant="light">{label}</Badge>;
}

```

### `frontend/components/phone-input/phone-input.tsx`

```tsx
'use client';

import { TextInput, type ElementProps, type TextInputProps } from '@mantine/core';
import type { ChangeEvent } from 'react';

import { formatPhoneInput } from './phone';

type PhoneInputProps = TextInputProps & ElementProps<'input', keyof TextInputProps>;

/**
 * Phone field that accepts only the 8 digits and adds the dash on its own (9999-9999).
 * Pasting "+504 9999-9999" keeps the 8 digits. Works with Mantine forms in uncontrolled mode.
 */
export function PhoneInput({ onChange, placeholder = '9999-9999', ...props }: PhoneInputProps) {
  function handleChange(event: ChangeEvent<HTMLInputElement>) {
    const input = event.currentTarget;
    const formatted = formatPhoneInput(input.value);
    if (formatted !== input.value) {
      const caret = input.selectionStart ?? input.value.length;
      const digitsBeforeCaret = input.value.slice(0, caret).replace(/\D/g, '').length;
      input.value = formatted;
      let position = 0;
      for (let seen = 0; position < formatted.length && seen < digitsBeforeCaret; position++) {
        if (/\d/.test(formatted[position])) seen++;
      }
      input.setSelectionRange(position, position);
    }
    onChange?.(event);
  }

  return <TextInput type="tel" inputMode="tel" placeholder={placeholder} {...props} onChange={handleChange} />;
}

```

### `frontend/features/users/temporary-password-modal.tsx`

```tsx
'use client';

import { Alert, Button, Code, CopyButton, Group, Modal, Stack, Text } from '@mantine/core';
import { IconBrandWhatsapp, IconCheck, IconCopy, IconInfoCircle } from '@tabler/icons-react';

import type { UserWithTemporaryPassword } from './types';

/** Shows a freshly generated temporary password. It cannot be seen again once closed. */
export function TemporaryPasswordModal({ result, onClose }: { result: UserWithTemporaryPassword; onClose: () => void }) {
  const { user, temporaryPassword } = result;
  const message = `Hola ${user.name}. Tu usuario de Inncosa Rentas: celular ${user.phone}, contraseña temporal ${temporaryPassword}. `
    + 'Al entrar te pedirá crear tu propia contraseña.';
  const whatsapp = `https://wa.me/504${user.phone.replace(/\D/g, '')}?text=${encodeURIComponent(message)}`;

  return (
    <Modal opened onClose={onClose} title="Contraseña temporal" closeOnClickOutside={false}>
      <Stack gap="md">
        <Text size="sm">
          Envía estos datos a <strong>{user.name}</strong>. Al entrar, la app le pedirá crear su propia contraseña.
        </Text>
        <Stack gap={4}>
          <Text size="xs" c="dimmed">Celular</Text>
          <Text fw={600}>{user.phone}</Text>
          <Text size="xs" c="dimmed" mt="xs">Contraseña temporal</Text>
          <Code block fz="xl" fw={700} style={{ letterSpacing: '0.08em' }}>{temporaryPassword}</Code>
        </Stack>
        <Alert color="yellow" icon={<IconInfoCircle size={18} />}>
          Cópiala ahora: por seguridad no se vuelve a mostrar. Si se pierde, genera otra.
        </Alert>
        <Group grow>
          <CopyButton value={temporaryPassword}>
            {({ copied, copy }) => (
              <Button variant="light" onClick={copy} leftSection={copied ? <IconCheck size={18} /> : <IconCopy size={18} />}>
                {copied ? 'Copiada' : 'Copiar'}
              </Button>
            )}
          </CopyButton>
          <Button component="a" href={whatsapp} target="_blank" rel="noopener noreferrer" color="green"
            leftSection={<IconBrandWhatsapp size={18} />}>
            WhatsApp
          </Button>
        </Group>
        <Button variant="default" onClick={onClose}>Listo</Button>
      </Stack>
    </Modal>
  );
}

```
