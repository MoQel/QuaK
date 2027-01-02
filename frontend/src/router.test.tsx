import type { ReactNode } from 'react';
import { render, screen } from '@testing-library/react';
import { MemoryRouter, useLocation, useRoutes } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

const auth = vi.hoisted(() => ({
    isAuthenticated: false,
    isLoading: false,
    login: vi.fn(),
}));

vi.mock('./contexts/AuthContext', () => ({
    AuthProvider: ({ children }: { children: ReactNode }) => children,
    useAuth: () => auth,
}));
vi.mock('./App', () => ({ default: () => <div>Project editor</div> }));
vi.mock('./pages/Home.tsx', () => ({ default: () => <div>My projects</div> }));
vi.mock('./pages/Profile', () => ({ default: () => <div>My profile</div> }));
vi.mock('./pages/Settings', () => ({ default: () => <div>My settings</div> }));
vi.mock('./pages/import/ImportPage', () => ({ default: () => <div>Import page</div> }));
vi.mock('./components/Layout', async () => {
    const { Outlet } = await import('react-router-dom');
    return {
        default: () => (
            <div data-testid="application-layout">
                <Outlet />
            </div>
        ),
    };
});

import { rememberReturnPath, takeReturnPath } from './components/auth/returnPath';
import { router } from './router';

function RouteHarness() {
    const location = useLocation();
    const content = useRoutes(router.routes);
    return (
        <>
            {content}
            <output data-testid="current-path">{location.pathname}</output>
        </>
    );
}

function visit(path: string) {
    render(
        <MemoryRouter initialEntries={[path]}>
            <RouteHarness />
        </MemoryRouter>,
    );
}

beforeEach(() => {
    auth.isAuthenticated = false;
    auth.isLoading = false;
    sessionStorage.clear();
});

afterEach(() => {
    vi.unstubAllGlobals();
});

describe('landing page with original application URLs', () => {
    it('shows the public landing page at home when signed out', () => {
        vi.stubGlobal('location', { hostname: 'quak.kit.edu' });
        visit('/');
        expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(
            'Build and simulate quantum circuits in your browser.',
        );
        expect(screen.queryByTestId('application-layout')).not.toBeInTheDocument();
        expect(screen.getByRole('button', { name: 'Continue with Google' })).toBeInTheDocument();
        expect(screen.getByRole('button', { name: 'Continue with GitHub' })).toBeInTheDocument();
        expect(screen.getByRole('img', { name: 'KIT - Karlsruher Institut für Technologie' })).toHaveAttribute(
            'src',
            '/kit-logo.svg',
        );
        expect(screen.getByRole('link', { name: 'Imprint' })).toHaveAttribute('href', 'https://www.kit.edu/legals.php');
        expect(screen.getByRole('link', { name: 'Data protection' })).toHaveAttribute(
            'href',
            'https://www.kit.edu/privacypolicy.php',
        );
    });

    it('hides KIT legal links outside a KIT hostname', () => {
        vi.stubGlobal('location', { hostname: 'quak.example.com' });
        visit('/');

        expect(screen.queryByRole('link', { name: 'Imprint' })).not.toBeInTheDocument();
        expect(screen.queryByRole('link', { name: 'Data protection' })).not.toBeInTheDocument();
    });

    it('waits for authentication before choosing landing or application', () => {
        auth.isLoading = true;
        visit('/');
        expect(screen.getByText('Loading...')).toBeInTheDocument();
        expect(screen.queryByText('My projects')).not.toBeInTheDocument();
        expect(screen.queryByText('Build and simulate quantum circuits in your browser.')).not.toBeInTheDocument();
    });

    it.each([
        ['/', 'My projects'],
        ['/profile', 'My profile'],
        ['/settings', 'My settings'],
        ['/project/example-id', 'Project editor'],
    ])('opens %s for signed-in users', (path, content) => {
        auth.isAuthenticated = true;
        visit(path);
        expect(screen.getByTestId('application-layout')).toHaveTextContent(content);
    });

    it.each(['/profile', '/settings', '/project/example-id'])('protects %s from signed-out visitors', async (path) => {
        visit(path);
        expect(await screen.findByRole('heading', { name: 'Sign in to QuaK' })).toBeInTheDocument();
        expect(screen.getByTestId('current-path')).toHaveTextContent(/^\/login$/);
        expect(screen.queryByTestId('application-layout')).not.toBeInTheDocument();
    });

    it('takes an authenticated visitor from sign-in to their projects', async () => {
        auth.isAuthenticated = true;
        visit('/login');
        expect(await screen.findByText('My projects')).toBeInTheDocument();
        expect(screen.getByTestId('current-path')).toHaveTextContent(/^\/$/);
    });

    it('opens an import link for signed-out visitors without redirecting', () => {
        visit('/import/imp1');
        expect(screen.getByText('Import page')).toBeInTheDocument();
        expect(screen.getByTestId('current-path')).toHaveTextContent(/^\/import\/imp1$/);
    });

    it('returns to the remembered page once after signing in', async () => {
        rememberReturnPath('/import/imp1');
        auth.isAuthenticated = true;
        visit('/');

        expect(await screen.findByText('Import page')).toBeInTheDocument();
        expect(screen.getByTestId('current-path')).toHaveTextContent(/^\/import\/imp1$/);
        expect(takeReturnPath()).toBeNull();
    });

    it('keeps the remembered page while the visitor is signed out', () => {
        rememberReturnPath('/import/imp1');
        visit('/');

        expect(screen.getByTestId('current-path')).toHaveTextContent(/^\/$/);
        expect(takeReturnPath()).toBe('/import/imp1');
    });

    it('does not show login providers while authentication is loading', () => {
        auth.isLoading = true;
        visit('/login');
        expect(screen.getByText('Loading...')).toBeInTheDocument();
        expect(screen.queryByRole('button', { name: 'Continue with Google' })).not.toBeInTheDocument();
        expect(screen.queryByRole('button', { name: 'Continue with GitHub' })).not.toBeInTheDocument();
    });

    it('retains the sign-in error message on the dedicated page', async () => {
        visit('/login?error=email_exists');
        expect(
            await screen.findByText('This email address is already associated with another sign-in method.'),
        ).toBeInTheDocument();
    });

    it('explains a cancelled sign-in on the dedicated page', async () => {
        visit('/login?error=login_failed');
        expect(await screen.findByText('The sign-in was cancelled or failed. Please try again.')).toBeInTheDocument();
    });

    it('returns to the remembered page when the sign-in failed', async () => {
        rememberReturnPath('/import/imp1');
        visit('/login?error=login_failed');

        expect(await screen.findByText('Import page')).toBeInTheDocument();
        expect(screen.getByTestId('current-path')).toHaveTextContent(/^\/import\/imp1$/);
    });

    it('shows the quantum not found page for unknown routes', () => {
        visit('/does/not/exist');
        expect(screen.getByRole('heading', { name: 'This page was in superposition' })).toBeInTheDocument();
        expect(screen.queryByTestId('application-layout')).not.toBeInTheDocument();
    });
});
