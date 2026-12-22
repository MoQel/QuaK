import React from 'react';
import { ArrowLeft } from 'lucide-react';
import { Link } from 'react-router-dom';

export const ImportShell: React.FC<{ children: React.ReactNode }> = ({ children }) => (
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

export const Spinner: React.FC = () => (
    <div className="mt-8 flex justify-center">
        <div className="h-10 w-10 animate-spin rounded-full border-b-2 border-landing-accent" aria-label="Loading" />
    </div>
);
