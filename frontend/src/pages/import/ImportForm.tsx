import React, { SubmitEvent, useState } from 'react';
import type { ImportResponse } from '@/api/dto/imports.ts';
import { LandingAlert } from '@/components/landing/LandingAlert';
import { LandingButton } from '@/components/landing/LandingButton';
import { useAuth } from '@/contexts/AuthContext';
import { Input } from '@quak/ui/input';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@quak/ui/select';
import { TargetOption } from './TargetOption';
import { useClaimImport } from './useClaimImport';
import { useOwnedProjects } from './useOwnedProjects';

type Target = 'NEW_PROJECT' | 'EXISTING_PROJECT';

const FIELD =
    'mt-2 w-full border-landing-border-strong bg-landing-surface focus-visible:border-landing-accent focus-visible:ring-landing-accent/30';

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
            <fieldset className="min-w-0 space-y-3">
                <legend className="sr-only">Where to add the code</legend>
                <TargetOption
                    label="New project"
                    checked={target === 'NEW_PROJECT'}
                    onSelect={() => setTarget('NEW_PROJECT')}
                >
                    <Input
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
                        <Select value={projectId} onValueChange={setSelectedProjectId}>
                            <SelectTrigger
                                aria-label="Project"
                                onFocus={() => setTarget('EXISTING_PROJECT')}
                                className={FIELD}
                            >
                                <SelectValue />
                            </SelectTrigger>
                            <SelectContent className="quak-landing text-left w-(--radix-select-trigger-width) border-landing-border-strong bg-landing-surface text-landing-ink">
                                {projects.map((project) => (
                                    <SelectItem
                                        key={project.id}
                                        value={project.id}
                                        className="focus:bg-landing-surface-tint"
                                    >
                                        {project.name}
                                    </SelectItem>
                                ))}
                            </SelectContent>
                        </Select>
                    )}
                </TargetOption>
            </fieldset>

            {error && <LandingAlert className="mt-5">{error}</LandingAlert>}

            <LandingButton type="submit" variant="accent" disabled={!canSubmit}>
                {submitting ? 'Importing…' : 'Import'}
            </LandingButton>
        </form>
    );
};
