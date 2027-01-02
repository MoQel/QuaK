import React from 'react';
import { useLocation, useParams } from 'react-router-dom';
import { ProviderLoginButtons } from '@/components/auth/ProviderLoginButtons';
import { useLoginError } from '@/hooks/useLoginError';
import { GUEST_DATA_NOTICE } from '@/components/guest/guestNotice';
import { LandingAlert } from '@/components/landing/LandingAlert';
import { useAuth } from '@/contexts/AuthContext';
import { ImportForm } from './ImportForm';
import { ImportShell, Spinner } from './ImportShell';
import { ImportSummary } from './ImportSummary';
import { usePendingImport } from './usePendingImport';
import '../LandingPageAlternative.css';

export const ImportPage: React.FC = () => {
    const { importId } = useParams<{ importId: string }>();
    const { pathname } = useLocation();
    const { isAuthenticated, guestEnabled, isLoading } = useAuth();
    const loginError = useLoginError();
    const state = usePendingImport(importId);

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
