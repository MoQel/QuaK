import React, { SubmitEvent, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api } from '@/api/api.ts';
import type { ProjectDetailsResponse } from '@/api/dto/filesystem.ts';
import type { ClaimImportRequest, ClaimImportResponse, ImportResponse } from '@/api/dto/imports.ts';
import { takeReturnPath } from '@/components/auth/returnPath';
import { LandingAlert } from '@/components/landing/LandingAlert';
import { useAuth } from '@/contexts/AuthContext';
import { openFileOnNextVisit } from './openFileOnNextVisit';
import { TargetOption } from './TargetOption';

type Target = 'NEW_PROJECT' | 'EXISTING_PROJECT';

const FIELD =
    'mt-2 block w-full rounded-lg border border-landing-border-strong bg-landing-surface px-3 py-2 text-sm text-landing-ink focus:border-landing-accent focus:outline-none';

function claimErrorMessage(error: unknown): string {
    if (!(error instanceof Error)) return 'The import failed.';
    return error.message === 'Unauthorized' ? 'Your session has expired. Reload the page to continue.' : error.message;
}

/** Visitors who are not signed in become a guest when they submit the form. */
export const ImportForm: React.FC<{ pendingImport: ImportResponse }> = ({ pendingImport }) => {
    const navigate = useNavigate();
    const { user, signInAsGuest } = useAuth();
    const userId = user?.userId;
    const [projects, setProjects] = useState<ProjectDetailsResponse[]>([]);
    const [target, setTarget] = useState<Target>('NEW_PROJECT');
    const [projectName, setProjectName] = useState(pendingImport.name);
    const [projectId, setProjectId] = useState('');
    const [loadFailed, setLoadFailed] = useState(false);
    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        if (!userId) return;
        api.get<ProjectDetailsResponse[]>('/api/project/')
            .then((all) => {
                const owned = all.filter((project) => project.owner?.userId === userId);
                setProjects(owned);
                setProjectId((current) => current || owned[0]?.id || '');
            })
            .catch(() => setLoadFailed(true));
    }, [userId]);

    const submit = async (event: SubmitEvent<HTMLFormElement>) => {
        event.preventDefault();
        setSubmitting(true);
        setError(null);
        const request: ClaimImportRequest = target === 'NEW_PROJECT' ? { target, projectName } : { target, projectId };
        try {
            if (!userId) await signInAsGuest();
            const claimed = await api.post<ClaimImportResponse>(`/api/imports/${pendingImport.id}/claim`, request, {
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

    let noProjectsHint = 'You do not own any projects yet.';
    if (!userId) noProjectsHint = 'Sign in to use one of your projects.';
    if (loadFailed) noProjectsHint = 'Your projects could not be loaded.';

    const canSubmit = !submitting && (target === 'NEW_PROJECT' ? projectName.trim() !== '' : projectId !== '');

    return (
        <form onSubmit={submit} className="mt-6 space-y-4 text-left">
            <fieldset className="space-y-3">
                <legend className="sr-only">Where to add the code</legend>
                <TargetOption
                    label="New project"
                    checked={target === 'NEW_PROJECT'}
                    onSelect={() => setTarget('NEW_PROJECT')}
                >
                    <input
                        aria-label="Project name"
                        value={projectName}
                        onChange={(e) => setProjectName(e.target.value)}
                        onFocus={() => setTarget('NEW_PROJECT')}
                        maxLength={100}
                        className={FIELD}
                    />
                </TargetOption>
                <TargetOption
                    label="Add to existing project"
                    checked={target === 'EXISTING_PROJECT'}
                    disabled={projects.length === 0}
                    onSelect={() => setTarget('EXISTING_PROJECT')}
                >
                    {projects.length === 0 ? (
                        <span className="mt-1 block text-landing-ink-muted">{noProjectsHint}</span>
                    ) : (
                        <select
                            aria-label="Project"
                            value={projectId}
                            onChange={(e) => setProjectId(e.target.value)}
                            onFocus={() => setTarget('EXISTING_PROJECT')}
                            className={FIELD}
                        >
                            {projects.map((project) => (
                                <option key={project.id} value={project.id}>
                                    {project.name}
                                </option>
                            ))}
                        </select>
                    )}
                </TargetOption>
            </fieldset>

            {error && <LandingAlert className="mt-5">{error}</LandingAlert>}

            <button
                type="submit"
                disabled={!canSubmit}
                className="w-full rounded-xl bg-landing-accent px-4 py-3 text-sm font-semibold text-white transition hover:bg-landing-accent-strong disabled:cursor-not-allowed disabled:opacity-50"
            >
                {submitting ? 'Importing…' : 'Import'}
            </button>
        </form>
    );
};
