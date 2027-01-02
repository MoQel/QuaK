import { beforeEach, describe, expect, it, vi } from 'vitest';
import { api } from '@/api/api.ts';
import { GROUP_MAIN } from '@/store/tabs/tabsSlice.ts';
import { openFileOnNextVisit, withOpenedTab } from './openFileOnNextVisit';

vi.mock('@/api/api.ts', () => ({
    api: { get: vi.fn(), put: vi.fn(() => Promise.resolve()) },
}));

const imported = { id: 'f-new', title: 'bell.qasm', language: 'qasm' };
const existing = { id: 'f-old', title: 'old.qasm', language: 'qasm' };

describe('withOpenedTab', () => {
    it('creates the main group when nothing was persisted', () => {
        expect(withOpenedTab(null, imported)).toEqual({
            activeGroupId: GROUP_MAIN,
            groups: [{ id: GROUP_MAIN, openTabs: [imported], activeTabId: 'f-new' }],
        });
    });

    it('adds the tab to the active group and keeps the others', () => {
        const persisted = {
            activeGroupId: 'group-right',
            groups: [
                { id: GROUP_MAIN, openTabs: [existing], activeTabId: 'f-old' },
                { id: 'group-right', openTabs: [], activeTabId: null },
            ],
        };

        expect(withOpenedTab(persisted, imported)).toEqual({
            activeGroupId: 'group-right',
            groups: [
                { id: GROUP_MAIN, openTabs: [existing], activeTabId: 'f-old' },
                { id: 'group-right', openTabs: [imported], activeTabId: 'f-new' },
            ],
        });
    });

    it('falls back to the first group when the active group is missing', () => {
        const persisted = {
            activeGroupId: 'gone',
            groups: [{ id: GROUP_MAIN, openTabs: [existing], activeTabId: 'f-old' }],
        };

        const result = withOpenedTab(persisted, imported);

        expect(result.activeGroupId).toBe(GROUP_MAIN);
        expect(result.groups[0].openTabs).toEqual([existing, imported]);
    });

    it('does not duplicate a tab that is already open', () => {
        const persisted = {
            activeGroupId: GROUP_MAIN,
            groups: [{ id: GROUP_MAIN, openTabs: [imported], activeTabId: null }],
        };

        expect(withOpenedTab(persisted, imported).groups[0].openTabs).toEqual([imported]);
    });
});

describe('openFileOnNextVisit', () => {
    beforeEach(() => vi.clearAllMocks());

    it('stores the file as focused tab of the project', async () => {
        vi.mocked(api.get).mockResolvedValue({ projectId: 'p1', tabsJson: 'not json' });

        await openFileOnNextVisit('p1', 'f-new', 'bell.qasm');

        expect(api.get).toHaveBeenCalledWith('/api/editor-state/p1');
        expect(api.put).toHaveBeenCalledWith('/api/editor-state/p1', {
            tabsJson: JSON.stringify(withOpenedTab(null, imported)),
        });
    });
});
