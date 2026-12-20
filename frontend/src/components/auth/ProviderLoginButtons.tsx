import React from 'react';
import { GithubMark, GoogleMark } from '@/components/brand/BrandMarks';
import { LandingButton } from '@/components/landing/LandingButton';
import { useAuth } from '@/contexts/AuthContext';
import { rememberReturnPath } from './returnPath';

interface ProviderLoginButtonsProps {
    /** Page to open after the login instead of the home page. */
    returnPath?: string;
}

export const ProviderLoginButtons: React.FC<ProviderLoginButtonsProps> = ({ returnPath }) => {
    const { login } = useAuth();

    const loginWith = (provider: 'google' | 'github') => {
        if (returnPath) rememberReturnPath(returnPath);
        login(provider);
    };

    return (
        <>
            <LandingButton variant="light" onClick={() => loginWith('google')}>
                <GoogleMark />
                Continue with Google
            </LandingButton>
            <LandingButton variant="dark" onClick={() => loginWith('github')}>
                <GithubMark />
                Continue with GitHub
            </LandingButton>
        </>
    );
};
