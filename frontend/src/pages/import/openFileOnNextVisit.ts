import { api } from '@/api/api.ts';
import { GROUP_MAIN } from '@/store/tabs/tabsSlice.ts';
import { EditorStateResponse, parsePersistedTabs, PersistedTabs } from '@/store/tabs/persistedTabs.ts';
import type { Tab } from '@/store/tabs/tabsTypes.ts';

/** Adds the tab to the active editor group and focuses it, keeping all other open tabs. */
export function withOpenedTab(persisted: PersistedTabs | null, tab: Tab): PersistedTabs {
    const groups = persisted?.groups.length ? persisted.groups : [{ id: GROUP_MAIN, openTabs: [], activeTabId: null }];
    const activeGroupId = groups.some((g) => g.id === persisted?.activeGroupId)
        ? persisted!.activeGroupId
        : groups[0].id;

    return {
        activeGroupId,
        groups: groups.map((group) =>
            group.id === activeGroupId
                ? {
                      ...group,
                      openTabs: group.openTabs.some((t) => t.id === tab.id) ? group.openTabs : [...group.openTabs, tab],
                      activeTabId: tab.id,
                  }
                : group,
        ),
    };
}

/** Stores the file as the focused tab of the project, so the editor shows it when the project opens. */
export async function openFileOnNextVisit(projectId: string, fileId: string, fileName: string): Promise<void> {
    const state = await api.get<EditorStateResponse>(`/api/editor-state/${projectId}`);
    const next = withOpenedTab(parsePersistedTabs(state.tabsJson), { id: fileId, title: fileName, language: 'qasm' });
    await api.put(`/api/editor-state/${projectId}`, { tabsJson: JSON.stringify(next) });
}
