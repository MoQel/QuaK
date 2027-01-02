import { useEffect, useState } from 'react';
import { api, ProblemDetailError } from '@/api/api.ts';
import type { ImportResponse } from '@/api/dto/imports.ts';

export type PendingImportState =
    | { status: 'loading' }
    | { status: 'ready'; pendingImport: ImportResponse }
    | { status: 'unavailable'; message: string };

function unavailableMessage(error: unknown): string {
    if (error instanceof ProblemDetailError) {
        if (error.status === 404) return 'This import does not exist. The link may be expired or incomplete.';
        if (error.status === 410) return error.detail ?? 'This import is no longer available.';
    }
    return 'The import could not be loaded. Please try again later.';
}

export function usePendingImport(importId: string | undefined): PendingImportState {
    const [state, setState] = useState<PendingImportState>({ status: 'loading' });

    useEffect(() => {
        if (!importId) return;
        let cancelled = false;
        api.get<ImportResponse>(`/api/v1/imports/${encodeURIComponent(importId)}`, {
            credentials: 'omit',
            skipRedirect: true,
        })
            .then((pendingImport) => !cancelled && setState({ status: 'ready', pendingImport }))
            .catch((error) => !cancelled && setState({ status: 'unavailable', message: unavailableMessage(error) }));
        return () => {
            cancelled = true;
        };
    }, [importId]);

    return state;
}
