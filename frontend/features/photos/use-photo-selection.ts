'use client';

import { useEffect, useRef, useState } from 'react';
import { optimizePhoto } from './optimize-photo';
import type { PreparedPhoto } from './types';

export function usePhotoSelection() {
  const [file, setFile] = useState<File | null>(null);
  const [prepared, setPrepared] = useState<PreparedPhoto | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [preparing, setPreparing] = useState(false);
  const revision = useRef(0);
  useEffect(() => () => { revision.current += 1; }, []);

  async function select(next: File | null) {
    const current = ++revision.current;
    setFile(next);
    setPrepared(null);
    setError(null);
    setPreparing(Boolean(next));
    if (!next) return;
    try {
      const blob = await optimizePhoto(next);
      if (current === revision.current) setPrepared({ blob, requestId: crypto.randomUUID() });
    } catch (failure) {
      if (current === revision.current) setError(failure instanceof Error ? failure.message : 'No pudimos preparar la fotografía.');
    } finally {
      if (current === revision.current) setPreparing(false);
    }
  }

  return { file, prepared, error, preparing, select };
}
