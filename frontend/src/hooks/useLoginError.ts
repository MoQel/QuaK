import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';

const PARAM = 'error';

const MESSAGES = new Map([
    ['email_exists', 'This email address is already associated with another sign-in method.'],
    ['login_failed', 'The sign-in was cancelled or failed. Please try again.'],
]);

/** Returns the message for a failed OAuth2 login that the backend reports in the URL, and cleans the URL up. */
export function useLoginError(): string | null {
    const [searchParams, setSearchParams] = useSearchParams();
    const hasError = searchParams.has(PARAM);
    const [message] = useState(() => MESSAGES.get(searchParams.get(PARAM) ?? '') ?? null);

    useEffect(() => {
        if (!hasError) return;
        setSearchParams(
            (params) => {
                params.delete(PARAM);
                return params;
            },
            { replace: true },
        );
    }, [hasError, setSearchParams]);

    return message;
}
