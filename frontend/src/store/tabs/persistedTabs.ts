import type { EditorGroup, Tab } from './tabsTypes.ts';

export interface EditorStateResponse {
    projectId: string;
    tabsJson: string | null;
}

export interface PersistedTabs {
    groups: EditorGroup[];
    activeGroupId: string;
}

const isTab = (value: unknown): value is Tab => {
    if (!value || typeof value !== 'object') return false;
    const tab = value as Tab;
    return typeof tab.id === 'string' && typeof tab.title === 'string' && typeof tab.language === 'string';
};

const isEditorGroup = (value: unknown): value is EditorGroup => {
    if (!value || typeof value !== 'object') return false;
    const group = value as EditorGroup;
    return (
        typeof group.id === 'string' &&
        (group.activeTabId === null || typeof group.activeTabId === 'string') &&
        Array.isArray(group.openTabs) &&
        group.openTabs.every(isTab)
    );
};

const isPersistedTabs = (value: unknown): value is PersistedTabs => {
    if (!value || typeof value !== 'object') return false;
    const persisted = value as PersistedTabs;
    return (
        typeof persisted.activeGroupId === 'string' &&
        Array.isArray(persisted.groups) &&
        persisted.groups.every(isEditorGroup)
    );
};

export const parsePersistedTabs = (tabsJson: string | null): PersistedTabs | null => {
    if (!tabsJson) return null;

    try {
        const parsed: unknown = JSON.parse(tabsJson);
        if (isPersistedTabs(parsed)) return parsed;
    } catch (error) {
        console.warn('Failed to parse persisted editor state', error);
    }
    return null;
};
