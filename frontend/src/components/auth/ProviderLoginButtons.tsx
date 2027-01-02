import React from 'react';
import { GithubMark, GoogleMark } from '@/components/brand/BrandMarks';
import { LandingButton } from '@/components/landing/LandingButton';
import { useAuth } from '@/contexts/AuthContext';

interface ProviderLoginButtonsProps {
    /** Page to open after the login instead of the home page. */
    returnPath?: string;
}

export const ProviderLoginButtons: React.FC<ProviderLoginButtonsProps> = ({ returnPath }) => {
    const { login } = useAuth();

    return (
        <>
            <LandingButton variant="light" onClick={() => login('google', returnPath)}>
                <GoogleMark />
                Continue with Google
            </LandingButton>
            <LandingButton variant="dark" onClick={() => login('github', returnPath)}>
                <GithubMark />
                Continue with GitHub
            </LandingButton>
        </>
    );
};
