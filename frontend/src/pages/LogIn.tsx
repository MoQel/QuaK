import React, { useState } from 'react';
import { UserRound } from 'lucide-react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '@/contexts/AuthContext';
import { ProviderLoginButtons } from '@/components/auth/ProviderLoginButtons';
import { peekReturnPath } from '@/lib/returnPath';
import { useLoginError } from '@/hooks/useLoginError';
import { GUEST_DATA_NOTICE } from '@/components/guest/guestNotice';
import { Separator } from '@quak/ui/separator';
import { LandingAlert } from '@/components/landing/LandingAlert';
import { LandingButton } from '@/components/landing/LandingButton';
import { LandingShell } from '@/components/landing/LandingShell';

export const LoginOptions: React.FC = () => {
    const { guestEnabled, signInAsGuest } = useAuth();
    const [guestPending, setGuestPending] = useState(false);
    const [guestError, setGuestError] = useState<string | null>(null);

    const continueAsGuest = () => {
        setGuestPending(true);
        setGuestError(null);
        signInAsGuest()
            .catch((error) => {
                console.error('Guest sign-in failed:', error);
                setGuestError('Guest access is currently unavailable. Please try again later.');
            })
            .finally(() => setGuestPending(false));
    };

    return (
        <div className="space-y-3">
            <ProviderLoginButtons />
            {guestEnabled && (
                <>
                    <div className="flex items-center gap-3 py-1 text-xs text-landing-ink-muted" aria-hidden="true">
                        <Separator className="flex-1 bg-landing-border-strong" />
                        or
                        <Separator className="flex-1 bg-landing-border-strong" />
                    </div>
                    <LandingButton variant="dashed" onClick={continueAsGuest} disabled={guestPending}>
                        <UserRound className="h-5 w-5" aria-hidden="true" />
                        Continue as guest
                    </LandingButton>
                    <p className="text-xs leading-5 text-landing-ink-muted">No account needed. {GUEST_DATA_NOTICE}</p>
                    {guestError && <LandingAlert>{guestError}</LandingAlert>}
                </>
            )}
        </div>
    );
};

export const LogIn: React.FC = () => {
    const { search } = useLocation();
    const returnPath = peekReturnPath();

    if (returnPath && new URLSearchParams(search).has('error')) {
        return <Navigate to={`${returnPath}${search}`} replace />;
    }
    return <LogInPage />;
};

const LogInPage: React.FC = () => {
    const { isAuthenticated, isLoading } = useAuth();
    const errorMessage = useLoginError();

    if (isLoading) {
        return (
            <div className="flex h-screen items-center justify-center">
                <div className="text-center">
                    <div className="mx-auto h-12 w-12 animate-spin rounded-full border-b-2 border-blue-500" />
                    <p className="mt-4 text-gray-600">Loading...</p>
                </div>
            </div>
        );
    }

    if (isAuthenticated) {
        return <Navigate to="/" replace />;
    }

    return (
        <LandingShell eyebrow="Workspace access">
            <h1 className="mt-3 text-3xl font-normal">Sign in to QuaK</h1>

            {errorMessage && <LandingAlert className="mt-5">{errorMessage}</LandingAlert>}

            <div className="mt-7">
                <LoginOptions />
            </div>
        </LandingShell>
    );
};

export default LogIn;
