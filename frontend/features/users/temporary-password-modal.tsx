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
