'use client';

import { Alert } from '@mantine/core';
import { IconWifiOff } from '@tabler/icons-react';
import { useSyncExternalStore } from 'react';

function subscribe(onChange: () => void) {
  window.addEventListener('online', onChange);
  window.addEventListener('offline', onChange);
  return () => {
    window.removeEventListener('online', onChange);
    window.removeEventListener('offline', onChange);
  };
}

export function ConnectionNotice() {
  const online = useSyncExternalStore(subscribe, () => navigator.onLine, () => true);

  return online ? null : (
    <Alert color="yellow" title="Sin conexión" icon={<IconWifiOff size={20} />} role="status" mb="md">
      Vuelve a conectarte para consultar datos o guardar cambios. Esta versión no guarda operaciones sin conexión.
    </Alert>
  );
}
