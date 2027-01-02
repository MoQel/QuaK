import React from 'react';
import { FileCode2 } from 'lucide-react';
import type { ImportResponse } from '@/api/dto/imports.ts';
import { LandingExternalLink } from '@/components/landing/LandingExternalLink';

export const ImportSummary: React.FC<{ pendingImport: ImportResponse }> = ({ pendingImport }) => {
    const { source } = pendingImport;
    return (
        <div className="mt-5 flex items-start gap-3 rounded-xl border border-landing-border-strong px-4 py-3 text-left">
            <FileCode2 className="mt-0.5 h-5 w-5 shrink-0 text-landing-accent-strong" />
            <div className="min-w-0 text-sm">
                <p className="truncate font-semibold">{pendingImport.fileName}</p>
                {source.name && (
                    <p className="break-words text-landing-ink-muted">
                        from{' '}
                        {source.url ? (
                            <LandingExternalLink
                                href={source.url}
                                className="underline hover:text-landing-accent-strong"
                            >
                                {source.name}
                            </LandingExternalLink>
                        ) : (
                            source.name
                        )}
                    </p>
                )}
            </div>
        </div>
    );
};
