import React, { useEffect, useState } from 'react';
import { ArrowLeft, FileCode2 } from 'lucide-react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { api, ProblemDetailError } from '@/api/api.ts';
import type { ProjectDetailsResponse } from '@/api/dto/filesystem.ts';
import type { ClaimImportRequest, ClaimImportResponse, ImportResponse } from '@/api/dto/imports.ts';
import { ProviderLoginButtons } from '@/components/auth/ProviderLoginButtons';
import { GUEST_DATA_NOTICE } from '@/components/guest/guestNotice';
import { LandingAlert } from '@/components/landing/LandingAlert';
import { useAuth } from '@/contexts/AuthContext';
import { openFileOnNextVisit } from './openFileOnNextVisit';
import '../LandingPageAlternative.css';

type LoadState =
    | { status: 'loading' }
    | { status: 'ready'; pendingImport: ImportResponse }
    | { status: 'unavailable'; message: string };

type Target = 'NEW_PROJECT' | 'EXISTING_PROJECT';

function unavailableMessage(error: unknown): string {
    if (error instanceof ProblemDetailError) {
        if (error.status === 404) return 'This import does not exist. The link may be incomplete.';
        if (error.status === 410) return error.detail ?? 'This import is no longer available.';
    }
    return 'The import could not be loaded. Please try again later.';
}

const Shell: React.FC<{ children: React.ReactNode }> = ({ children }) => (
    <main className="quak-landing min-h-screen bg-landing-canvas-warm text-landing-ink">
        <div className="h-1.5 bg-landing-accent" />
        <div className="mx-auto flex min-h-[calc(100vh-0.375rem)] max-w-[1180px] flex-col px-5 py-8 sm:px-8">
            <Link
                to="/"
                className="inline-flex w-fit items-center gap-2 text-sm text-landing-ink-muted hover:text-landing-accent-strong"
            >
                <ArrowLeft className="h-4 w-4" />
                QuaK
            </Link>
            <section className="my-auto w-full max-w-md self-center rounded-3xl border border-landing-border-strong bg-landing-surface-raised p-7 sm:p-10">
                <p className="text-xs font-bold uppercase tracking-[0.15em] text-landing-ink-muted">Import</p>
                {children}
            </section>
        </div>
    </main>
);

const Spinner: React.FC = () => (
    <div className="mt-8 flex justify-center">
        <div className="h-10 w-10 animate-spin rounded-full border-b-2 border-landing-accent" aria-label="Loading" />
    </div>
);

const ImportSummary: React.FC<{ pendingImport: ImportResponse }> = ({ pendingImport }) => {
    const { source } = pendingImport;
    return (
        <div className="mt-5 flex items-start gap-3 rounded-xl border border-landing-border-strong px-4 py-3 text-left">
            <FileCode2 className="mt-0.5 h-5 w-5 shrink-0 text-landing-accent-strong" />
            <div className="min-w-0 text-sm">
                <p className="truncate font-semibold">{pendingImport.fileName}</p>
                {source.name && (
                    <p className="text-landing-ink-muted">
                        from{' '}
                        {source.url ? (
                            <a
                                href={source.url}
                                target="_blank"
                                rel="noopener noreferrer"
                                className="underline hover:text-landing-accent-strong"
                            >
                                {source.name}
                            </a>
                        ) : (
                            source.name
                        )}
                    </p>
                )}
            </div>
        </div>
    );
};

/** Visitors who are not signed in become a guest when they submit the form. */
const ImportForm: React.FC<{ pendingImport: ImportResponse }> = ({ pendingImport }) => {
    const navigate = useNavigate();
    const { user, signInAsGuest } = useAuth();
    const userId = user?.userId;
    const [projects, setProjects] = useState<ProjectDetailsResponse[]>([]);
    const [target, setTarget] = useState<Target>('NEW_PROJECT');
    const [projectName, setProjectName] = useState(pendingImport.name);
    const [projectId, setProjectId] = useState('');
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
            .catch(() => setProjects([]));
    }, [userId]);

    const submit = async (event: React.FormEvent) => {
        event.preventDefault();
        setSubmitting(true);
        setError(null);
        const request: ClaimImportRequest = target === 'NEW_PROJECT' ? { target, projectName } : { target, projectId };
        try {
            if (!userId) await signInAsGuest();
            const claimed = await api.post<ClaimImportResponse>(`/api/imports/${pendingImport.id}/claim`, request);
            await openFileOnNextVisit(claimed.projectId, claimed.fileId, claimed.fileName).catch(() => undefined);
            navigate(`/project/${claimed.projectId}`, { replace: true });
        } catch (err) {
            setError(err instanceof Error ? err.message : 'The import failed.');
            setSubmitting(false);
        }
    };

    const canSubmit = !submitting && (target === 'NEW_PROJECT' ? projectName.trim() !== '' : projectId !== '');

    return (
        <form onSubmit={submit} className="mt-6 space-y-4 text-left">
            <fieldset className="space-y-3">
                <legend className="sr-only">Where to add the code</legend>
                <label className="flex cursor-pointer items-start gap-3 rounded-xl border border-landing-border-strong p-4 has-[:checked]:border-landing-accent">
                    <input
                        type="radio"
                        name="target"
                        className="mt-1 accent-landing-accent"
                        aria-label="New project"
                        checked={target === 'NEW_PROJECT'}
                        onChange={() => setTarget('NEW_PROJECT')}
                    />
                    <span className="flex-1 text-sm">
                        <span className="font-semibold">New project</span>
                        <input
                            aria-label="Project name"
                            value={projectName}
                            onChange={(e) => setProjectName(e.target.value)}
                            onFocus={() => setTarget('NEW_PROJECT')}
                            maxLength={100}
                            className="mt-2 block w-full rounded-lg border border-landing-border-strong bg-landing-surface px-3 py-2 text-sm text-landing-ink focus:border-landing-accent focus:outline-none"
                        />
                    </span>
                </label>
                <label
                    className={`flex items-start gap-3 rounded-xl border border-landing-border-strong p-4 has-[:checked]:border-landing-accent ${
                        projects.length === 0 ? 'cursor-not-allowed opacity-50' : 'cursor-pointer'
                    }`}
                >
                    <input
                        type="radio"
                        name="target"
                        className="mt-1 accent-landing-accent"
                        aria-label="Add to existing project"
                        checked={target === 'EXISTING_PROJECT'}
                        disabled={projects.length === 0}
                        onChange={() => setTarget('EXISTING_PROJECT')}
                    />
                    <span className="flex-1 text-sm">
                        <span className="font-semibold">Add to existing project</span>
                        {projects.length === 0 ? (
                            <span className="mt-1 block text-landing-ink-muted">
                                {userId ? 'You do not own any projects yet.' : 'Sign in to use one of your projects.'}
                            </span>
                        ) : (
                            <select
                                aria-label="Project"
                                value={projectId}
                                onChange={(e) => setProjectId(e.target.value)}
                                onFocus={() => setTarget('EXISTING_PROJECT')}
                                className="mt-2 block w-full rounded-lg border border-landing-border-strong bg-landing-surface px-3 py-2 text-sm text-landing-ink focus:border-landing-accent focus:outline-none"
                            >
                                {projects.map((project) => (
                                    <option key={project.id} value={project.id}>
                                        {project.name}
                                    </option>
                                ))}
                            </select>
                        )}
                    </span>
                </label>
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

export const ImportPage: React.FC = () => {
    const { importId } = useParams<{ importId: string }>();
    const { pathname } = useLocation();
    const { isAuthenticated, guestEnabled, isLoading } = useAuth();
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
            <Shell>
                <h1 className="mt-3 text-3xl font-normal">Open in QuaK</h1>
                <Spinner />
            </Shell>
        );
    }

    if (state.status === 'unavailable') {
        return (
            <Shell>
                <h1 className="mt-3 text-3xl font-normal">Import unavailable</h1>
                <LandingAlert className="mt-5">{state.message}</LandingAlert>
                <p className="mt-5 text-sm text-landing-ink-muted">
                    Export the code again from the application you came from.
                </p>
            </Shell>
        );
    }

    return (
        <Shell>
            <h1 className="mt-3 text-3xl font-normal">Open in QuaK</h1>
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
        </Shell>
    );
};

export default ImportPage;
