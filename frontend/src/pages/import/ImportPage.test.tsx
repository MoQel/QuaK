import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { api, ProblemDetailError } from '@/api/api.ts';
import type { ImportResponse } from '@/api/dto/imports.ts';
import { rememberReturnPath, takeReturnPath } from '@/lib/returnPath';
import { ImportPage } from './ImportPage';
import { openFileOnNextVisit } from './openFileOnNextVisit';

const auth = vi.hoisted(() => ({
    user: null as { userId: string } | null,
    isAuthenticated: false,
    isLoading: false,
    guestEnabled: true,
    login: vi.fn(),
    signInAsGuest: vi.fn(),
}));

vi.mock('@/contexts/AuthContext', () => ({ useAuth: () => auth }));
vi.mock('./openFileOnNextVisit', () => ({ openFileOnNextVisit: vi.fn(() => Promise.resolve()) }));
vi.mock('@/api/api.ts', async (importOriginal) => {
    const original = await importOriginal<typeof import('@/api/api.ts')>();
    return { ...original, api: { get: vi.fn(), post: vi.fn() } };
});

const pendingImport: ImportResponse = {
    id: 'imp1',
    openUrl: 'http://localhost:5173/import/imp1',
    expiresAt: '2026-11-18T15:30:00Z',
    name: 'Bell state',
    fileName: 'bell.qasm',
    source: { name: 'ProvideQ', url: 'https://provideq.example.org/42' },
};

const projects = [
    { id: 'p-own', name: 'Mine', owner: { userId: 'u1' } },
    { id: 'p-second', name: 'My second', owner: { userId: 'u1' } },
    { id: 'p-shared', name: 'Shared with me', owner: { userId: 'someone-else' } },
];

function mockGet(importResult: ImportResponse | Error) {
    vi.mocked(api.get).mockImplementation((endpoint: string) => {
        if (endpoint.startsWith('/api/v1/imports/')) {
            return importResult instanceof Error ? Promise.reject(importResult) : Promise.resolve(importResult);
        }
        if (endpoint === '/api/project/') return Promise.resolve(projects);
        return Promise.reject(new Error(`unexpected ${endpoint}`));
    });
}

function visit(path = '/import/imp1') {
    render(
        <MemoryRouter initialEntries={[path]}>
            <Routes>
                <Route path="/import/:importId" element={<ImportPage />} />
                <Route path="/project/:projectId" element={<div>Project editor</div>} />
            </Routes>
        </MemoryRouter>,
    );
}

function signIn() {
    auth.user = { userId: 'u1' };
    auth.isAuthenticated = true;
}

beforeEach(() => {
    vi.clearAllMocks();
    auth.user = null;
    auth.isAuthenticated = false;
    auth.isLoading = false;
    auth.guestEnabled = true;
    auth.signInAsGuest.mockResolvedValue(undefined);
    sessionStorage.clear();
});

describe('ImportPage', () => {
    it('explains an expired import', async () => {
        mockGet(new ProblemDetailError({ status: 410, detail: 'The import has expired.' }));
        visit();

        expect(await screen.findByRole('heading', { name: 'Import unavailable' })).toBeInTheDocument();
        expect(screen.getByRole('alert')).toHaveTextContent('The import has expired.');
    });

    it('explains an unknown import', async () => {
        mockGet(new ProblemDetailError({ status: 404 }));
        visit();

        expect(await screen.findByRole('alert')).toHaveTextContent(
            'This import does not exist. The link may be expired',
        );
    });

    it('asks signed-out visitors to sign in when guest access is disabled', async () => {
        auth.guestEnabled = false;
        mockGet(pendingImport);
        visit();

        expect(await screen.findByText('bell.qasm')).toBeInTheDocument();
        expect(screen.getByRole('link', { name: 'ProvideQ' })).toHaveAttribute(
            'href',
            'https://provideq.example.org/42',
        );
        expect(screen.getByRole('button', { name: 'Continue with Google' })).toBeInTheDocument();
        expect(screen.queryByRole('button', { name: 'Import' })).not.toBeInTheDocument();
    });

    it('signs visitors in as guest before importing', async () => {
        mockGet(pendingImport);
        vi.mocked(api.post).mockResolvedValue({ projectId: 'p-new', fileId: 'f-new', fileName: 'bell.qasm' });
        visit();

        expect(await screen.findByText(/You import as a guest/)).toBeInTheDocument();
        expect(screen.getByText('Sign in to use one of your projects.')).toBeInTheDocument();
        expect(auth.signInAsGuest).not.toHaveBeenCalled();
        expect(api.get).not.toHaveBeenCalledWith('/api/project/');

        fireEvent.click(screen.getByRole('button', { name: 'Import' }));

        expect(await screen.findByText('Project editor')).toBeInTheDocument();
        expect(auth.signInAsGuest).toHaveBeenCalledOnce();
        expect(auth.signInAsGuest.mock.invocationCallOrder[0]).toBeLessThan(
            vi.mocked(api.post).mock.invocationCallOrder[0],
        );
    });

    it('keeps the import when the guest sign-in fails', async () => {
        auth.signInAsGuest.mockRejectedValue(new Error('Guest access is unavailable.'));
        mockGet(pendingImport);
        visit();

        fireEvent.click(await screen.findByRole('button', { name: 'Import' }));

        expect(await screen.findByRole('alert')).toHaveTextContent('Guest access is unavailable.');
        expect(api.post).not.toHaveBeenCalled();
    });

    it.each([
        ['Continue with Google', 'google'],
        ['Continue with GitHub', 'github'],
    ])('remembers the import for the way back with "%s"', async (button, provider) => {
        mockGet(pendingImport);
        visit();

        fireEvent.click(await screen.findByRole('button', { name: button }));

        expect(auth.login).toHaveBeenCalledWith(provider, '/import/imp1');
    });

    it.each([
        ['login_failed', 'The sign-in was cancelled or failed.'],
        ['email_exists', 'This email address is already associated with another sign-in method.'],
    ])('explains the failed sign-in "%s" and still offers the import', async (error, message) => {
        mockGet(pendingImport);
        visit(`/import/imp1?error=${error}`);

        expect(await screen.findByRole('alert')).toHaveTextContent(message);
        expect(screen.getByRole('button', { name: 'Import' })).toBeEnabled();
        expect(screen.getByRole('button', { name: 'Continue with GitHub' })).toBeInTheDocument();
    });

    it('imports into a new project and opens it', async () => {
        signIn();
        mockGet(pendingImport);
        vi.mocked(api.post).mockResolvedValue({ projectId: 'p-new', fileId: 'f-new', fileName: 'bell.qasm' });
        visit();

        const name = await screen.findByRole('textbox', { name: 'Project name' });
        expect(name).toHaveValue('Bell state');
        fireEvent.change(name, { target: { value: 'My Bell' } });
        fireEvent.click(screen.getByRole('button', { name: 'Import' }));

        expect(await screen.findByText('Project editor')).toBeInTheDocument();
        expect(api.post).toHaveBeenCalledWith(
            '/api/imports/imp1/claim',
            {
                target: 'NEW_PROJECT',
                projectName: 'My Bell',
            },
            { skipRedirect: true },
        );
        expect(auth.signInAsGuest).not.toHaveBeenCalled();
        expect(openFileOnNextVisit).toHaveBeenCalledWith('p-new', 'f-new', 'bell.qasm');
    });

    it('offers only owned projects as existing target', async () => {
        signIn();
        mockGet(pendingImport);
        Element.prototype.scrollIntoView = vi.fn();
        vi.mocked(api.post).mockResolvedValue({ projectId: 'p-second', fileId: 'f-new', fileName: 'bell.qasm' });
        visit();

        const select = await screen.findByRole('combobox', { name: 'Project' });
        expect(select).toHaveTextContent('Mine');
        fireEvent.focus(select);
        expect(screen.getByRole('radio', { name: 'Add to existing project' })).toBeChecked();

        fireEvent.keyDown(select, { key: 'Enter' });
        expect(screen.getAllByRole('option').map((option) => option.textContent)).toEqual(['Mine', 'My second']);
        fireEvent.keyDown(screen.getByRole('option', { name: 'My second' }), { key: 'Enter' });
        fireEvent.click(screen.getByRole('button', { name: 'Import' }));

        await waitFor(() =>
            expect(api.post).toHaveBeenCalledWith(
                '/api/imports/imp1/claim',
                {
                    target: 'EXISTING_PROJECT',
                    projectId: 'p-second',
                },
                { skipRedirect: true },
            ),
        );
    });

    it('shows why a claim failed and stays on the page', async () => {
        signIn();
        mockGet(pendingImport);
        vi.mocked(api.post).mockRejectedValue(
            new ProblemDetailError({ status: 410, detail: 'The import was already claimed.' }),
        );
        visit();

        fireEvent.click(await screen.findByRole('button', { name: 'Import' }));

        expect(await screen.findByRole('alert')).toHaveTextContent('The import was already claimed.');
        expect(screen.queryByText('Project editor')).not.toBeInTheDocument();
    });

    it('loads the import without sending the session', async () => {
        mockGet(pendingImport);
        visit();

        await screen.findByText('bell.qasm');
        expect(api.get).toHaveBeenCalledWith('/api/v1/imports/imp1', { credentials: 'omit', skipRedirect: true });
    });

    it('explains an expired session instead of leaving the page', async () => {
        signIn();
        mockGet(pendingImport);
        vi.mocked(api.post).mockRejectedValue(new Error('Unauthorized'));
        visit();

        fireEvent.click(await screen.findByRole('button', { name: 'Import' }));

        expect(await screen.findByRole('alert')).toHaveTextContent('Your session has expired.');
    });

    it('forgets the return path and opens the project even if the tab cannot be stored', async () => {
        signIn();
        rememberReturnPath('/import/imp1');
        mockGet(pendingImport);
        vi.mocked(api.post).mockResolvedValue({ projectId: 'p-new', fileId: 'f-new', fileName: 'bell.qasm' });
        vi.mocked(openFileOnNextVisit).mockRejectedValueOnce(new Error('offline'));
        visit();

        fireEvent.click(await screen.findByRole('button', { name: 'Import' }));

        expect(await screen.findByText('Project editor')).toBeInTheDocument();
        expect(takeReturnPath()).toBeNull();
    });
});
