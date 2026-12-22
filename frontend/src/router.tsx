import { useEffect } from 'react';
import { createBrowserRouter, RouteObject, useLocation, useNavigate } from 'react-router-dom';
import Project from './App';
import LandingPage from './pages/LandingPageAlternative';
import LogIn from './pages/LogIn';
import Home from './pages/Home.tsx';
import Profile from './pages/Profile';
import Settings from './pages/Settings';
import { QuantumErrorPage, RouteErrorPage } from './pages/error/QuantumErrorPage';
import ImportPage from './pages/import/ImportPage';
import { takeReturnPath } from './components/auth/returnPath';
import Layout from './components/Layout';
import { AuthProvider, useAuth } from './contexts/AuthContext';
import { ProtectedRoute } from './components/ProtectedRoute';

// Keep the application's original URLs while making the home URL public to visitors.
function LandingOrApplication() {
    const { isAuthenticated, isLoading } = useAuth();
    const { pathname } = useLocation();
    const navigate = useNavigate();

    useEffect(() => {
        if (pathname !== '/' || !isAuthenticated) return;
        const returnPath = takeReturnPath();
        if (returnPath) void navigate(returnPath, { replace: true });
    }, [pathname, isAuthenticated, navigate]);

    if (pathname === '/' && !isLoading && !isAuthenticated) {
        return <LandingPage />;
    }

    return (
        <ProtectedRoute>
            <Layout />
        </ProtectedRoute>
    );
}

const routes: RouteObject[] = [
    {
        path: '/login',
        errorElement: <RouteErrorPage />,
        element: (
            <AuthProvider>
                <LogIn />
            </AuthProvider>
        ),
    },
    {
        path: '/import/:importId',
        errorElement: <RouteErrorPage />,
        element: (
            <AuthProvider>
                <ImportPage />
            </AuthProvider>
        ),
    },
    {
        path: '/',
        errorElement: <RouteErrorPage />,
        element: (
            <AuthProvider>
                <LandingOrApplication />
            </AuthProvider>
        ),
        children: [
            {
                index: true,
                element: <Home />,
            },
            {
                path: 'project/:projectId',
                element: <Project />,
            },
            {
                path: 'profile',
                element: <Profile />,
            },
            {
                path: 'settings',
                element: <Settings />,
            },
        ],
    },
    {
        path: '*',
        errorElement: <RouteErrorPage />,
        element: (
            <AuthProvider>
                <QuantumErrorPage kind="not-found" />
            </AuthProvider>
        ),
    },
];

export const router = createBrowserRouter(routes);
