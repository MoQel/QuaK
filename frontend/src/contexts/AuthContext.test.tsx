import type { ReactNode } from 'react';
import { act, render, renderHook, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { peekReturnPath, rememberReturnPath } from '@/components/auth/returnPath';
import { AuthProvider, useAuth } from './AuthContext';

const api = vi.hoisted(() => ({ post: vi.fn() }));

vi.mock('@/api/api', () => ({ api }));

const wrapper = ({ children }: { children: ReactNode }) => <AuthProvider>{children}</AuthProvider>;

const renderAuth = async () => {
    const hook = renderHook(() => useAuth(), { wrapper });
    await waitFor(() => expect(hook.result.current.isLoading).toBe(false));
    return hook;
};

const stubAuthStatus = (status: object) =>
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: true, json: async () => status }));

describe('AuthProvider', () => {
    beforeEach(() => {
        vi.clearAllMocks();
        sessionStorage.clear();
    });

    afterEach(() => {
        vi.unstubAllGlobals();
    });

    it('reports whether guest access is enabled for signed-out visitors', async () => {
        stubAuthStatus({ authenticated: false, userId: null, guest: false, guestEnabled: true });

        const { result } = await renderAuth();

        expect(result.current).toMatchObject({ isAuthenticated: false, isGuest: false, guestEnabled: true });
    });

    it('recognises a guest session', async () => {
        stubAuthStatus({ authenticated: true, userId: 'u-1', guest: true, guestEnabled: true });

        const { result } = await renderAuth();

        expect(result.current).toMatchObject({ isAuthenticated: true, isGuest: true, guestEnabled: true });
    });

    it('signs in as guest through the backend', async () => {
        stubAuthStatus({ authenticated: false, userId: null, guest: false, guestEnabled: true });
        api.post.mockResolvedValue({ authenticated: true, userId: 'u-2', guest: true, guestEnabled: true });

        const { result } = await renderAuth();

        await act(() => result.current.signInAsGuest());

        expect(api.post).toHaveBeenCalledWith('/api/auth/guest');
        await waitFor(() =>
            expect(result.current).toMatchObject({ isAuthenticated: true, isGuest: true, guestEnabled: true }),
        );
    });

    it('marks the guest for an upgrade before redirecting to the provider', async () => {
        stubAuthStatus({ authenticated: true, userId: 'u-1', guest: true, guestEnabled: true });
        const location = { href: '' };
        vi.stubGlobal('location', location);
        api.post.mockResolvedValue('');

        const { result } = await renderAuth();

        await act(() => result.current.upgradeGuest('github'));

        expect(api.post).toHaveBeenCalledWith('/api/auth/guest/upgrade');
        expect(location.href).toMatch(/\/oauth2\/authorization\/github$/);
    });

    it('remembers only the return path of the latest login', async () => {
        stubAuthStatus({ authenticated: false, userId: null, guest: false, guestEnabled: true });
        vi.stubGlobal('location', { href: '' });
        const { result } = await renderAuth();

        act(() => result.current.login('google', '/import/imp1'));
        expect(peekReturnPath()).toBe('/import/imp1');

        act(() => result.current.login('github'));
        expect(peekReturnPath()).toBeNull();
    });

    it('forgets the return path of an abandoned login when continuing as guest', async () => {
        stubAuthStatus({ authenticated: false, userId: null, guest: false, guestEnabled: true });
        api.post.mockResolvedValue({ authenticated: true, userId: 'u-2', guest: true, guestEnabled: true });
        rememberReturnPath('/import/imp1');
        const { result } = await renderAuth();

        await act(() => result.current.signInAsGuest());

        expect(peekReturnPath()).toBeNull();
    });

    it.each([
        ['a network failure', vi.fn().mockRejectedValue(new TypeError('Failed to fetch'))],
        ['a bad gateway', vi.fn().mockResolvedValue({ ok: false, status: 502 })],
    ])('shows the unavailable page instead of the application after %s', async (_, failingFetch) => {
        vi.spyOn(console, 'error').mockImplementation(() => {});
        vi.stubGlobal('fetch', failingFetch);

        render(
            <AuthProvider>
                <p>Application</p>
            </AuthProvider>,
        );

        expect(await screen.findByRole('heading', { name: 'Our qubits decohered' })).toBeInTheDocument();
        expect(screen.queryByText('Application')).not.toBeInTheDocument();
    });

    it('keeps the application when the server answers with an error', async () => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false, status: 500 }));

        render(
            <AuthProvider>
                <p>Application</p>
            </AuthProvider>,
        );

        expect(await screen.findByText('Application')).toBeInTheDocument();
    });
});
