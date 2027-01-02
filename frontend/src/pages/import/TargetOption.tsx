import React from 'react';
import { cn } from '@quak/ui/lib/utils';

interface TargetOptionProps {
    label: string;
    checked: boolean;
    disabled?: boolean;
    onSelect: () => void;
    children: React.ReactNode;
}

export const TargetOption: React.FC<TargetOptionProps> = ({ label, checked, disabled, onSelect, children }) => (
    <label
        className={cn(
            'flex items-start gap-3 rounded-xl border border-landing-border-strong p-4 has-[input:checked]:border-landing-accent',
            disabled ? 'cursor-not-allowed opacity-50' : 'cursor-pointer',
        )}
    >
        <input
            type="radio"
            name="target"
            className="mt-1 accent-landing-accent"
            aria-label={label}
            checked={checked}
            disabled={disabled}
            onChange={onSelect}
        />
        <span className="min-w-0 flex-1 text-sm">
            <span className="font-semibold">{label}</span>
            {children}
        </span>
    </label>
);
