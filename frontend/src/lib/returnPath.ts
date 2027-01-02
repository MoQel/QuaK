const KEY = 'quak.returnPath';

/** Remembers the page to come back to after an OAuth2 login, which always ends on the home page. */
export function rememberReturnPath(path: string) {
    sessionStorage.setItem(KEY, path);
}

export function peekReturnPath(): string | null {
    return sessionStorage.getItem(KEY);
}

/** Returns the remembered page once, or null if there is none. */
export function takeReturnPath(): string | null {
    const path = sessionStorage.getItem(KEY);
    sessionStorage.removeItem(KEY);
    return path;
}
