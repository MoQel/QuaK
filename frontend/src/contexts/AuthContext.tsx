import { createContext, useCallback, useContext, useEffect, useMemo, useState, ReactNode } from 'react';
import { api } from '@/api/api';
import { API_BASE_URL } from '@/api/backendUrls';
import type { AuthStatusResponse } from '@/api/dto/auth';
import { rememberReturnPath, takeReturnPath } from '@/components/auth/returnPath';
import { QuantumErrorPage } from '@/pages/error/QuantumErrorPage';

// Minimal user identity for AuthContext
interface User {
    userId: string;
    guest: boolean;
}

interface AuthContextType {
    user: User | null;
    isAuthenticated: boolean;
    isGuest: boolean;
    guestEnabled: boolean;
    isLoading: boolean;
    /** Returns to `returnPath` after the login, or to the home page without it. */
    login: (provider?: 'google' | 'github', returnPath?: string) => void;
    signInAsGuest: () => Promise<void>;
    upgradeGuest: (provider: 'google' | 'github') => Promise<void>;
    logout: () => void;
    checkAuthStatus: () => Promise<void>;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const useAuth = () => {
    const context = useContext(AuthContext);
    if (!context) {
        throw new Error('useAuth must be used within an AuthProvider');
    }
    return context;
};

interface AuthProviderProps {
    children: ReactNode;
}

export const AuthProvider = ({ children }: AuthProviderProps) => {
    const [user, setUser] = useState<User | null>(null);
    const [guestEnabled, setGuestEnabled] = useState(false);
    const [isLoading, setIsLoading] = useState(true);
    const [backendUnavailable, setBackendUnavailable] = useState(false);

    const checkAuthStatus = useCallback(async () => {
        try {
            const response = await fetch(`${API_BASE_URL}/api/auth/user`, {
                credentials: 'include', // Important: include cookies
            });

            setBackendUnavailable(response.status >= 502 && response.status <= 504);
            if (response.ok) {
                const data: AuthStatusResponse = await response.json();
                setGuestEnabled(data.guestEnabled);
                if (data.authenticated && data.userId) {
                    setUser({ userId: data.userId, guest: data.guest });
                } else {
                    setUser(null);
                }
            } else {
                setUser(null);
            }
        } catch (error) {
            console.error('Failed to check auth status:', error);
            setBackendUnavailable(error instanceof TypeError);
            setUser(null);
        } finally {
            setIsLoading(false);
        }
    }, []);

    useEffect(() => {
        void checkAuthStatus();
    }, [checkAuthStatus]);

    const login = useCallback((provider: 'google' | 'github' = 'google', returnPath?: string) => {
        if (returnPath) rememberReturnPath(returnPath);
        else takeReturnPath();
        // Redirect to backend OAuth2 login endpoint
        globalThis.location.href = `${API_BASE_URL}/oauth2/authorization/${provider}`;
    }, []);

    const signInAsGuest = useCallback(async () => {
        const data = await api.post<AuthStatusResponse>('/api/auth/guest');
        takeReturnPath();
        if (data.userId) {
            setUser({ userId: data.userId, guest: true });
        }
    }, []);

    const upgradeGuest = useCallback(
        (provider: 'google' | 'github') => api.post('/api/auth/guest/upgrade').then(() => login(provider)),
        [login],
    );

    const logout = useCallback(() => {
        api.post('/api/auth/logout')
            .catch((error) => console.error('Logout failed:', error))
            .finally(() => {
                // Redirect to home page to ensure all states are cleared
                globalThis.location.href = '/';
            });
    }, []);

    const value = useMemo<AuthContextType>(
        () => ({
            user,
            isAuthenticated: !!user,
            isGuest: !!user?.guest,
            guestEnabled,
            isLoading,
            login,
            signInAsGuest,
            upgradeGuest,
            logout,
            checkAuthStatus,
        }),
        [user, guestEnabled, isLoading, login, signInAsGuest, upgradeGuest, logout, checkAuthStatus],
    );

    return (
        <AuthContext.Provider value={value}>
            {backendUnavailable ? <QuantumErrorPage kind="unavailable" /> : children}
        </AuthContext.Provider>
    );
};
