import React, { SubmitEvent, useState } from 'react';
import type { ImportResponse } from '@/api/dto/imports.ts';
import { LandingAlert } from '@/components/landing/LandingAlert';
import { useAuth } from '@/contexts/AuthContext';
import { TargetOption } from './TargetOption';
import { useClaimImport } from './useClaimImport';
import { useOwnedProjects } from './useOwnedProjects';

type Target = 'NEW_PROJECT' | 'EXISTING_PROJECT';

const FIELD =
    'mt-2 block w-full rounded-lg border border-landing-border-strong bg-landing-surface px-3 py-2 text-sm text-landing-ink focus:border-landing-accent focus:outline-none';

export const ImportForm: React.FC<{ pendingImport: ImportResponse }> = ({ pendingImport }) => {
    const userId = useAuth().user?.userId;
    const { projects, loadFailed } = useOwnedProjects(userId);
    const { claim, submitting, error } = useClaimImport(pendingImport.id);
    const [target, setTarget] = useState<Target>('NEW_PROJECT');
    const [projectName, setProjectName] = useState(pendingImport.name);
    const [selectedProjectId, setSelectedProjectId] = useState<string | null>(null);
    const projectId = selectedProjectId ?? projects[0]?.id ?? '';

    const submit = (event: SubmitEvent<HTMLFormElement>) => {
        event.preventDefault();
        void claim(target === 'NEW_PROJECT' ? { target, projectName } : { target, projectId });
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
                            onChange={(e) => setSelectedProjectId(e.target.value)}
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
