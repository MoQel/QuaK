import React from 'react';
import { FileCode2 } from 'lucide-react';
import type { ImportResponse } from '@/api/dto/imports.ts';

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
