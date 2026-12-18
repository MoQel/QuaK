import type { ReactNode } from 'react';
import './MeasurementCircuit.css';

function Gate({ x, children }: Readonly<{ x: number; children: ReactNode }>) {
    return (
        <g transform={`translate(${x} 16)`}>
            <rect className="fill-landing-canvas stroke-landing-ink" width="48" height="48" />
            {children}
        </g>
    );
}

/** A nine-qubit register. */
export function MeasurementCircuit({ code }: Readonly<{ code: string }>) {
    const result = `|${code}⟩`;

    return (
        <svg
            viewBox="0 0 530 80"
            className="measurement-circuit w-full overflow-visible fill-landing-ink font-report-mono text-[24px]"
            aria-hidden="true"
        >
            <text x="-6" y="48">
                |0⟩
            </text>

            <path className="fill-none stroke-landing-wire stroke-[1.5]" d="M50 40 H358 M78 50 L90 30" />
            <text className="text-[14px]" x="84" y="24" textAnchor="middle">
                9
            </text>
            <circle className="measurement-photon fill-landing-accent" cx="56" cy="40" r="5" />

            <Gate x={116}>
                <text x="24" y="32" textAnchor="middle">
                    H
                    <tspan className="text-[14px]" dy="-10">
                        ⊗9
                    </tspan>
                </text>
            </Gate>

            <Gate x={230}>
                <g className="fill-none stroke-landing-ink stroke-[1.5]">
                    <path d="M8 36 A16 16 0 0 1 40 36" />
                    <path className="measurement-needle" d="M24 36 V12" />
                </g>
            </Gate>

            <g transform="translate(364 62)" className="text-[64px] tracking-[-0.06em]">
                <text className="measurement-ghost fill-landing-accent opacity-0">{result}</text>
                <text className="measurement-result">{result}</text>
            </g>
        </svg>
    );
}
