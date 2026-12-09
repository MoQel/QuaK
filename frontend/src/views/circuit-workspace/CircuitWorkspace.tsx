import {
    CircuitDragProvider,
    CircuitStoreProvider,
    CircuitToolbar,
    CircuitView,
    CircuitWorkspaceShell,
    LibraryView,
} from '@quak/circuit-editor';
import { usePanelData } from '@/contexts/panel/PanelDataContext.ts';

import { useEffect, useState } from 'react';
import { useDispatch } from 'react-redux';
import { toast } from 'sonner';

import { Button } from '@quak/ui/button';
import { Card, CardContent } from '@quak/ui/card';
import { CircuitTabBar } from '@/views/circuit-workspace/CircuitTabBar.tsx';
import { useCircuitTabs } from '@/contexts/CircuitTabsContext.tsx';
import { api } from '@/api/api.ts';
import { OperationDefinitionResponse, SubcircuitOption } from '@quak/circuit-core';
import { useProject } from '@/contexts/ProjectContext.tsx';
import { openTab } from '@/store/tabs/tabsSlice.ts';
import { NewSubcircuitDialog } from '@/views/circuit-workspace/NewSubcircuitDialog.tsx';
import { removeSubcircuit, useSubcircuitOptions } from '@/views/circuit-workspace/subcircuits.ts';
import { QuantikzExportButton } from '@/views/circuit-workspace/notation/QuantikzExportButton.tsx';
import { ParseEditorButton } from '@/views/circuit-workspace/ParseEditorButton.tsx';

const LIBRARY_VISIBILITY_STORAGE_KEY = 'circuit-workspace-library-collapsed';

function CircuitWorkspaceContent() {
    const { setSelectedOperation } = usePanelData();
    const {
        activeCircuitTabId,
        activeCircuit,
        setActiveCircuit,
        activeCircuitError,
        activeCircuitLoading,
        reloadActiveCircuit,
    } = useCircuitTabs();
    const [operations, setOperations] = useState<OperationDefinitionResponse[]>([]);
    const dispatch = useDispatch();

    const { projectId } = useProject();
    const { options: subcircuits, reload: reloadSubcircuits } = useSubcircuitOptions(projectId, activeCircuit?.id);
    const [isNewSubcircuitOpen, setIsNewSubcircuitOpen] = useState(false);

    const openSubcircuit = (option: SubcircuitOption) =>
        dispatch(openTab({ tab: { id: option.fileId, title: option.name, language: '' } }));

    const handleRemoveSubcircuit = async (option: SubcircuitOption) => {
        try {
            await removeSubcircuit(option.fileId);
            reloadSubcircuits();
            toast.success(`Removed ${option.name} from library`);
        } catch (error) {
            toast.error(error instanceof Error ? error.message : 'Could not remove subcircuit');
        }
    };
    const [initialCollapsed] = useState(() => localStorage.getItem(LIBRARY_VISIBILITY_STORAGE_KEY) === 'true');

    // Load the gate library once; the editor takes it as data.
    useEffect(() => {
        api.get<OperationDefinitionResponse[]>('/api/operations')
            .then(setOperations)
            .catch((e) => console.error('Failed to fetch quantum operations:', e));
    }, []);

    // A file can be open while its circuit is still loading or after the fetch failed.
    const renderEditor = () => {
        if (!activeCircuitTabId) return <NoFileOpen />;
        if (!activeCircuit) {
            return (
                <CircuitUnavailable
                    error={activeCircuitError}
                    loading={activeCircuitLoading}
                    onRetry={reloadActiveCircuit}
                />
            );
        }
        return (
            <CircuitView
                header={<CircuitTabBar />}
                footer={
                    <div className="shrink-0 overflow-x-auto border-t border-border bg-bg-subtle px-4 py-2">
                        <CircuitToolbar
                            start={
                                <>
                                    <QuantikzExportButton circuit={activeCircuit} />
                                    <ParseEditorButton circuit={activeCircuit} setCircuit={setActiveCircuit} />
                                </>
                            }
                        />
                    </div>
                }
                subcircuits={subcircuits}
            />
        );
    };

    return (
        <CircuitWorkspaceShell
            defaultCollapsed={initialCollapsed}
            onCollapsedChange={(collapsed) => localStorage.setItem(LIBRARY_VISIBILITY_STORAGE_KEY, String(collapsed))}
            library={
                <>
                    <LibraryView
                        operations={operations}
                        onOperationSelect={setSelectedOperation}
                        subcircuits={subcircuits}
                        onNewSubcircuit={projectId ? () => setIsNewSubcircuitOpen(true) : undefined}
                        onOpenSubcircuit={openSubcircuit}
                        onRemoveSubcircuit={handleRemoveSubcircuit}
                    />
                    <NewSubcircuitDialog
                        open={isNewSubcircuitOpen}
                        onOpenChange={setIsNewSubcircuitOpen}
                        projectId={projectId}
                        currentCircuitId={activeCircuit?.id}
                        currentFileId={activeCircuitTabId ?? undefined}
                        known={subcircuits}
                        onAdded={reloadSubcircuits}
                    />
                </>
            }
            editor={renderEditor()}
        />
    );
}

// Mirrors the code editor's "No file open" state.
function NoFileOpen() {
    return (
        <Card className="h-full overflow-hidden border-none rounded-none bg-bg-subtle p-0 gap-0">
            <CardContent className="flex h-full items-center justify-center p-0 text-gray-500">
                No file open
            </CardContent>
        </Card>
    );
}

function CircuitUnavailable({
    error,
    loading,
    onRetry,
}: Readonly<{ error: string | null; loading: boolean; onRetry: () => void }>) {
    return (
        <Card className="h-full overflow-hidden border-none rounded-none bg-bg-subtle p-0 gap-0">
            <CardContent className="flex flex-col h-full p-0">
                <CircuitTabBar />
                <div className="flex flex-1 items-center justify-center p-6 text-center">
                    <div className="max-w-sm rounded-xl border border-dashed border-border bg-background/80 p-6 shadow-sm">
                        <div className="text-sm font-semibold text-text">
                            {error ? 'Circuit could not be loaded' : 'Loading circuit'}
                        </div>
                        <p className="mt-2 text-sm text-muted-foreground">
                            {error ??
                                (loading
                                    ? 'The circuit for this file is being prepared.'
                                    : 'The circuit is not available yet.')}
                        </p>
                        {error && (
                            <Button className="mt-4" size="sm" onClick={onRetry}>
                                Retry
                            </Button>
                        )}
                    </div>
                </div>
            </CardContent>
        </Card>
    );
}

export function CircuitWorkspace() {
    const { activeCircuit, setActiveCircuit } = useCircuitTabs();

    // An edit is a local change plus the debounced full-circuit save in CircuitTabsContext.
    return (
        <CircuitStoreProvider circuit={activeCircuit} setCircuit={setActiveCircuit}>
            <CircuitDragProvider>
                <CircuitWorkspaceContent />
            </CircuitDragProvider>
        </CircuitStoreProvider>
    );
}
