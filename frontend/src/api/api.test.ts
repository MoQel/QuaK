import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { api } from './api';

const fetchMock = vi.fn<typeof fetch>();

function sentHeaders() {
    return fetchMock.mock.calls[0][1]?.headers;
}

beforeEach(() => {
    fetchMock.mockImplementation(() => Promise.resolve(Response.json({})));
    vi.stubGlobal('fetch', fetchMock);
    document.cookie = 'XSRF-TOKEN=token-1';
});

afterEach(() => {
    document.cookie = 'XSRF-TOKEN=; max-age=0';
    fetchMock.mockReset();
    vi.unstubAllGlobals();
});

describe('CSRF token', () => {
    it('is sent with requests that include the session cookie', async () => {
        await api.post('/api/project', { name: 'Demo' });

        expect(sentHeaders()).toHaveProperty('X-XSRF-TOKEN', 'token-1');
    });

    it('is left out of requests without credentials', async () => {
        await api.get('/api/v1/imports/imp1', { credentials: 'omit' });

        expect(sentHeaders()).not.toHaveProperty('X-XSRF-TOKEN');
    });
});
