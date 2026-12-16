import React from 'react';
import { useRouteError } from 'react-router-dom';
import './QuantumErrorPage.css';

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

/** A nine-qubit register, just wide enough for the error codes, whose measurement yields the code. */
function Circuit({ code }: Readonly<{ code: string }>) {
    const ket = `|${code}⟩`;

    return (
        <svg
            viewBox="0 0 530 80"
            className="quantum-error-circuit mt-10 w-full overflow-visible fill-landing-ink font-report-mono text-[24px]"
            aria-hidden="true"
        >
            <text x="-6" y="48">
                |0⟩
            </text>
            <path className="fill-none stroke-landing-wire stroke-[1.5]" d="M50 40 H358 M78 50 L90 30" />
            <text className="text-[14px]" x="84" y="24" textAnchor="middle">
                9
            </text>
            <circle className="quantum-error-photon fill-landing-accent" cx="56" cy="40" r="5" />
            <rect className="fill-landing-canvas stroke-landing-ink" x="116" y="16" width="48" height="48" />
            <text x="140" y="48" textAnchor="middle">
                H
                <tspan className="text-[14px]" dy="-10">
                    ⊗9
                </tspan>
            </text>
            <rect className="fill-landing-canvas stroke-landing-ink" x="230" y="16" width="48" height="48" />
            <g className="fill-none stroke-landing-ink stroke-[1.5]">
                <path d="M238 52 A16 16 0 0 1 270 52" />
                <path className="quantum-error-needle" d="M254 52 V28" />
            </g>
            <g className="text-[64px] tracking-[-0.06em]">
                <text className="quantum-error-ghost fill-landing-accent opacity-0" x="364" y="62">
                    {ket}
                </text>
                <text className="quantum-error-code" x="364" y="62">
                    {ket}
                </text>
            </g>
        </svg>
    );
}

export const QuantumErrorPage: React.FC<QuantumErrorPageProps> = ({ kind, details }) => {
    const { code, title, description } = ERRORS[kind];

    return (
        <main className="grid min-h-screen place-items-center bg-landing-canvas px-6 py-16 text-left font-report text-lg text-landing-ink">
            <div className="w-full max-w-xl">
                <p className="text-[1.375rem] leading-tight text-landing-ink-muted">QuaK measurement report</p>
                <p className="sr-only">Error {code}</p>
                <Circuit code={code} />
                <h1 className="mt-10 text-[1.75rem] leading-tight">{title}</h1>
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

export default QuantumErrorPage;
