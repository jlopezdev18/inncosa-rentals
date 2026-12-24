'use client';

import { Button, Modal, Stack, Text } from '@mantine/core';
import { useDisclosure } from '@mantine/hooks';
import { IconDownload, IconHelpCircle } from '@tabler/icons-react';
import { useEffect, useState, useSyncExternalStore } from 'react';

type InstallPromptEvent = Event & {
  prompt(): Promise<void>;
  userChoice: Promise<{ outcome: 'accepted' | 'dismissed'; platform: string }>;
};

type InstallNavigator = Navigator & { standalone?: boolean };

function subscribeDisplay(onChange: () => void) {
  const media = window.matchMedia('(display-mode: standalone)');
  media.addEventListener('change', onChange);
  return () => media.removeEventListener('change', onChange);
}

function getStandalone() {
  return window.matchMedia('(display-mode: standalone)').matches || (navigator as InstallNavigator).standalone === true;
}

const subscribePlatform = () => () => {};

function getIOS() {
  return /iPad|iPhone|iPod/.test(navigator.userAgent) ||
    (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);
}

/** onBrand: placed on the burgundy side navigation, so the button turns white. */
export function InstallControl({ onBrand = false }: Readonly<{ onBrand?: boolean }>) {
  const [installPrompt, setInstallPrompt] = useState<InstallPromptEvent | null>(null);
  const [installed, setInstalled] = useState(false);
  const [prompting, setPrompting] = useState(false);
  const [helpOpened, { open: openHelp, close: closeHelp }] = useDisclosure();
  const standalone = useSyncExternalStore(subscribeDisplay, getStandalone, () => false);
  const isIOS = useSyncExternalStore(subscribePlatform, getIOS, () => false);

  useEffect(() => {
    const onPrompt = (event: Event) => {
      event.preventDefault();
      setInstallPrompt(event as InstallPromptEvent);
    };
    const onInstalled = () => {
      setInstalled(true);
      setInstallPrompt(null);
      closeHelp();
    };
    window.addEventListener('beforeinstallprompt', onPrompt);
    window.addEventListener('appinstalled', onInstalled);
    return () => {
      window.removeEventListener('beforeinstallprompt', onPrompt);
      window.removeEventListener('appinstalled', onInstalled);
    };
  }, [closeHelp]);

  async function install() {
    if (!installPrompt || prompting) return;
    const event = installPrompt;
    setInstallPrompt(null);
    setPrompting(true);
    try {
      await event.prompt();
      await event.userChoice;
    } catch (error) {
      console.error('No se pudo abrir la instalación de Inncosa.', error);
      openHelp();
    } finally {
      setPrompting(false);
    }
  }

  if (standalone || installed) return null;

  return (
    <>
      <Stack gap="xs">
        {installPrompt || prompting ? (
          <Button fullWidth variant={onBrand ? 'white' : 'filled'} leftSection={<IconDownload size={18} />} loading={prompting} onClick={() => void install()}>
            Instalar app
          </Button>
        ) : (
          <Button fullWidth variant={onBrand ? 'white' : 'light'} leftSection={<IconHelpCircle size={18} />} onClick={openHelp}>
            Cómo instalar la app
          </Button>
        )}
        <Text size="xs" c={onBrand ? 'white' : 'dimmed'} ta="center">Accede a Inncosa desde tu pantalla de inicio.</Text>
      </Stack>
      <Modal opened={helpOpened} onClose={closeHelp} title="Instalar Inncosa Rentas" centered>
        <Stack gap="md">
          {isIOS ? (
            <Text>En Safari de iPhone o iPad, abre Compartir y selecciona Agregar a inicio. Confirma con Agregar.</Text>
          ) : (
            <>
              <Text>En Chrome o Edge, abre el menú del navegador y busca Instalar app o Agregar a pantalla de inicio.</Text>
              <Text size="sm" c="dimmed">En iPhone o iPad, abre la aplicación en Safari y usa Compartir → Agregar a inicio.</Text>
            </>
          )}
          <Text size="sm" c="dimmed">Si la opción no aparece, comprueba que usas un navegador compatible y una conexión segura. La aplicación necesita internet para consultar datos y guardar cambios.</Text>
          <Button onClick={closeHelp}>Entendido</Button>
        </Stack>
      </Modal>
    </>
  );
}
