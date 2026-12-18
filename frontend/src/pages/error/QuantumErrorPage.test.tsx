import { fireEvent, render, screen } from '@testing-library/react';
import { RouterProvider, createMemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { QuantumErrorPage, RouteErrorPage } from './QuantumErrorPage';

afterEach(() => {
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
});

describe('QuantumErrorPage', () => {
    it('shows the not found state with only the way home', () => {
        render(<QuantumErrorPage kind="not-found" />);

        expect(screen.getByRole('heading', { name: 'This page was in superposition' })).toBeInTheDocument();
        expect(screen.getByText('Error 404')).toBeInTheDocument();
        expect(screen.getByRole('link', { name: 'Reset to |0⟩' })).toHaveAttribute('href', '/');
        expect(screen.queryByRole('button', { name: 'Re-run' })).not.toBeInTheDocument();
    });

    it('reloads the page to re-run', () => {
        const reload = vi.fn();
        vi.stubGlobal('location', { reload });
        render(<QuantumErrorPage kind="unavailable" />);

        fireEvent.click(screen.getByRole('button', { name: 'Re-run' }));

        expect(reload).toHaveBeenCalledOnce();
    });
});

describe('RouteErrorPage', () => {
    it('shows a crashed route as an unexpected error with its message', () => {
        vi.spyOn(console, 'error').mockImplementation(() => {});
        const Crash = () => {
            throw new TypeError('Cannot read properties of undefined');
        };
        const router = createMemoryRouter([{ path: '/', element: <Crash />, errorElement: <RouteErrorPage /> }]);

        render(<RouterProvider router={router} />);

        expect(screen.getByRole('heading', { name: 'Something got entangled the wrong way' })).toBeInTheDocument();
        expect(screen.getByText('Cannot read properties of undefined')).toBeInTheDocument();
    });
});
