import React from 'react';
import { useRouteError } from 'react-router-dom';
import { MeasurementCircuit } from './MeasurementCircuit';

const ERRORS = {
    'not-found': {
        code: '404',
        title: 'This page was in superposition',
        description:
            'It both existed and did not, right up until you looked. The measurement came out as "did not". Check the address or head back to your projects.',
    },
    unavailable: {
        code: '503',
        title: 'Our qubits decohered',
        description:
            'QuaK cannot reach its server right now. It is most likely restarting and will be back in a moment. Your saved work is safe.',
    },
    unexpected: {
        code: '500',
        title: 'Something got entangled the wrong way',
        description:
            'An unexpected error occurred. Reloading the page usually untangles it. If it keeps happening, please let us know.',
    },
};

const GATE_CLASS =
    'cursor-pointer border border-landing-ink px-4 py-2 hover:bg-landing-ink hover:text-landing-canvas focus-visible:bg-landing-ink focus-visible:text-landing-canvas';

interface QuantumErrorPageProps {
    kind: keyof typeof ERRORS;
    /** Message of the underlying error, shown below the description. */
    details?: string;
}

export const QuantumErrorPage: React.FC<QuantumErrorPageProps> = ({ kind, details }) => {
    const { code, title, description } = ERRORS[kind];

    return (
        <main className="grid min-h-screen place-items-center bg-landing-canvas px-6 py-16 text-left font-report text-lg text-landing-ink">
            <div className="w-full max-w-xl">
                <p className="text-[1.375rem] leading-tight text-landing-ink-muted">QuaK measurement report</p>
                <p className="sr-only">Error {code}</p>
                <div className="my-10">
                    <MeasurementCircuit code={code} />
                </div>
                <h1 className="text-[1.75rem] leading-tight">{title}</h1>
                <p className="mt-4 text-pretty text-landing-ink-secondary">{description}</p>
                {details && (
                    <p className="mt-4 font-report-mono text-base break-words text-landing-ink-secondary">{details}</p>
                )}

                <div className="mt-10 flex gap-4 font-report-mono text-base">
                    {kind !== 'not-found' && (
                        <button type="button" onClick={() => globalThis.location.reload()} className={GATE_CLASS}>
                            Re-run
                        </button>
                    )}
                    <a href="/" className={GATE_CLASS}>
                        Reset to |0⟩
                    </a>
                </div>
            </div>
        </main>
    );
};

/** Router error element: whatever crashed while rendering a route. */
export const RouteErrorPage: React.FC = () => {
    const error = useRouteError();
    return <QuantumErrorPage kind="unexpected" details={error instanceof Error ? error.message : String(error)} />;
};
