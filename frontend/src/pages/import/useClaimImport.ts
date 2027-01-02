import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api } from '@/api/api.ts';
import type { ClaimImportRequest, ClaimImportResponse } from '@/api/dto/imports.ts';
import { useAuth } from '@/contexts/AuthContext';
import { takeReturnPath } from '@/lib/returnPath';
import { openFileOnNextVisit } from './openFileOnNextVisit';

function claimErrorMessage(error: unknown): string {
    if (!(error instanceof Error)) return 'The import failed.';
    return error.message === 'Unauthorized' ? 'Your session has expired. Reload the page to continue.' : error.message;
}

interface ClaimImport {
    claim: (request: ClaimImportRequest) => Promise<void>;
    submitting: boolean;
    error: string | null;
}

/** Adds the import to a project and opens it. Visitors who are not signed in become a guest first. */
export function useClaimImport(importId: string): ClaimImport {
    const navigate = useNavigate();
    const { user, signInAsGuest } = useAuth();
    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState<string | null>(null);

    const claim = async (request: ClaimImportRequest) => {
        setSubmitting(true);
        setError(null);
        try {
            if (!user) await signInAsGuest();
            const claimed = await api.post<ClaimImportResponse>(`/api/imports/${importId}/claim`, request, {
                skipRedirect: true,
            });
            takeReturnPath();
            await openFileOnNextVisit(claimed.projectId, claimed.fileId, claimed.fileName).catch(() => undefined);
            void navigate(`/project/${claimed.projectId}`, { replace: true });
        } catch (err) {
            setError(claimErrorMessage(err));
            setSubmitting(false);
        }
    };

    return { claim, submitting, error };
}
