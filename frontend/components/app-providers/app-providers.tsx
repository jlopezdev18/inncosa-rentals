'use client';

import { MantineProvider } from '@mantine/core';
import { Notifications } from '@mantine/notifications';
import { MutationCache, QueryCache, QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { useState } from 'react';

import { AuthProvider, authKeys } from '@/features/auth/auth-context';
import { theme } from '@/theme';

type AppProvidersProps = {
  children: React.ReactNode;
};

/** Every feature's API error carries the HTTP status. A 401 means the session ended (expired, logged out elsewhere, deactivated). */
function isSessionEnded(error: unknown) {
  return typeof error === 'object' && error !== null && 'status' in error && error.status === 401;
}

export function AppProviders({ children }: AppProvidersProps) {
  const [queryClient] = useState(() => {
    const onError = (error: unknown) => {
      // Clearing the user sends AuthGate back to the login screen.
      if (isSessionEnded(error) && client.getQueryData(authKeys.me)) client.setQueryData(authKeys.me, null);
    };
    const client: QueryClient = new QueryClient({
      queryCache: new QueryCache({ onError }),
      mutationCache: new MutationCache({ onError }),
      defaultOptions: {
        queries: {
          retry: (failureCount, error) => !isSessionEnded(error) && failureCount < 1,
          staleTime: 30_000,
        },
      },
    });
    return client;
  });

  return (
    <QueryClientProvider client={queryClient}>
      <MantineProvider theme={theme} defaultColorScheme="light">
        <Notifications position="top-right" />
        <AuthProvider>{children}</AuthProvider>
      </MantineProvider>
    </QueryClientProvider>
  );
}
