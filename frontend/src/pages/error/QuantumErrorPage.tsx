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

interface QuantumErrorPageProps {
    kind: keyof typeof ERRORS;
    /** Message of the underlying error, shown below the description. */
    details?: string;
}

/** A nine-qubit register, just wide enough for the error codes, whose measurement yields the code. */
function Circuit({ code }: Readonly<{ code: string }>) {
    const ket = `|${code}⟩`;

    return (
        <svg viewBox="0 0 530 80" className="quantum-error-circuit mt-10 w-full" aria-hidden="true">
            <text x="-6" y="48">
                |ψ⟩
            </text>
            <path className="quantum-error-wire" d="M50 40 H358 M78 50 L90 30" />
            <text className="quantum-error-small" x="84" y="24" textAnchor="middle">
                9
            </text>
            <circle className="quantum-error-photon" cx="56" cy="40" r="5" />
            <rect x="116" y="16" width="48" height="48" />
            <text x="140" y="48" textAnchor="middle">
                H
                <tspan className="quantum-error-small" dy="-10">
                    ⊗9
                </tspan>
            </text>
            <rect x="230" y="16" width="48" height="48" />
            <path d="M238 52 A16 16 0 0 1 270 52" />
            <path className="quantum-error-needle" d="M254 52 V28" />
            <text className="quantum-error-code quantum-error-ghost" x="364" y="62">
                {ket}
            </text>
            <text className="quantum-error-code" x="364" y="62">
                {ket}
            </text>
        </svg>
    );
}

export const QuantumErrorPage: React.FC<QuantumErrorPageProps> = ({ kind, details }) => {
    const { code, title, description } = ERRORS[kind];

    return (
        <main className="quantum-error grid min-h-screen place-items-center bg-landing-canvas px-6 py-16 text-left text-lg text-landing-ink">
            <div className="w-full max-w-xl">
                <p className="text-[1.375rem] leading-tight text-landing-ink-muted">QuaK measurement report</p>
                <p className="sr-only">Error {code}</p>
                <Circuit code={code} />
                <h1 className="mt-10 text-[1.75rem] leading-tight">{title}</h1>
                <p className="mt-4 text-pretty text-landing-ink-secondary">{description}</p>
                {details && (
                    <p className="quantum-error-mono mt-4 text-base break-words text-landing-ink-secondary">
                        {details}
                    </p>
                )}

                <div className="quantum-error-mono mt-10 flex gap-4 text-base">
                    {kind !== 'not-found' && (
                        <button
                            type="button"
                            onClick={() => globalThis.location.reload()}
                            className="quantum-error-gate"
                        >
                            Re-run
                        </button>
                    )}
                    <a href="/" className="quantum-error-gate">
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
