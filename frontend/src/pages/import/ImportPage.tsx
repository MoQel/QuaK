import React, { useEffect, useState } from 'react';
import { useLocation, useParams } from 'react-router-dom';
import { api, ProblemDetailError } from '@/api/api.ts';
import type { ImportResponse } from '@/api/dto/imports.ts';
import { ProviderLoginButtons } from '@/components/auth/ProviderLoginButtons';
import { useLoginError } from '@/components/auth/useLoginError';
import { GUEST_DATA_NOTICE } from '@/components/guest/guestNotice';
import { LandingAlert } from '@/components/landing/LandingAlert';
import { useAuth } from '@/contexts/AuthContext';
import { ImportForm } from './ImportForm';
import { ImportShell, Spinner } from './ImportShell';
import { ImportSummary } from './ImportSummary';
import '../LandingPageAlternative.css';

type LoadState =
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

export const ImportPage: React.FC = () => {
    const { importId } = useParams<{ importId: string }>();
    const { pathname } = useLocation();
    const { isAuthenticated, guestEnabled, isLoading } = useAuth();
    const loginError = useLoginError();
    const [state, setState] = useState<LoadState>({ status: 'loading' });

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

    if (state.status === 'loading' || isLoading) {
        return (
            <ImportShell>
                <h1 className="mt-3 text-3xl font-normal">Open in QuaK</h1>
                <Spinner />
            </ImportShell>
        );
    }

    if (state.status === 'unavailable') {
        return (
            <ImportShell>
                <h1 className="mt-3 text-3xl font-normal">Import unavailable</h1>
                <LandingAlert className="mt-5">{state.message}</LandingAlert>
                <p className="mt-5 text-sm text-landing-ink-muted">
                    Export the code again from the application you came from.
                </p>
            </ImportShell>
        );
    }

    return (
        <ImportShell>
            <h1 className="mt-3 text-3xl font-normal">Open in QuaK</h1>
            {loginError && !isAuthenticated && <LandingAlert className="mt-5">{loginError}</LandingAlert>}
            <ImportSummary pendingImport={state.pendingImport} />
            {(isAuthenticated || guestEnabled) && <ImportForm pendingImport={state.pendingImport} />}
            {!isAuthenticated && (
                <>
                    <p className="mt-6 text-sm text-landing-ink-muted">
                        {guestEnabled
                            ? `You import as a guest. ${GUEST_DATA_NOTICE} Sign in first to keep your work:`
                            : 'Sign in to add this code to your projects.'}
                    </p>
                    <div className="mt-4 space-y-3">
                        <ProviderLoginButtons returnPath={pathname} />
                    </div>
                </>
            )}
        </ImportShell>
    );
};

export default ImportPage;
