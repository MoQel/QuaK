import React, { useMemo, useRef } from 'react';
import styles from '#circuit-editor.module.css';
import { ContextMenu, ContextMenuContent, ContextMenuItem, ContextMenuTrigger } from '@quak/ui/context-menu';
import { getSelectorKey, QuantumOperationDto, RegisterResponse, formatRotationAngle } from '@quak/circuit-core';
import { getOperationDefinition, OperationDefinition } from '#operations.ts';
import { CELL_WIDTH, getSelectorVisualY, isSelectorCollapsed, LOOP_GATE_SCALE, QUBIT_HEIGHT } from '../util/layout.ts';
import { TextIcon } from '@quak/ui/text-icon';
import { FlatQubit } from '../util/types.ts';
import { DragData } from '#types.ts';

const SELECTION_SHADOW = '0 0 0 3px var(--selection), 0 0 10px var(--selection)';

interface ElementaryQuantumGateProps {
    operation: QuantumOperationDto;
    registers: RegisterResponse[];
    flatQubits: FlatQubit[];
    layerIdx: number;
    measurementColor?: string;
    isGhost?: boolean;
    /** Drawn slightly smaller when the gate sits inside a repetition frame, so the box has room. */
    isInLoop?: boolean;
    onDragStart: (operationSize: number, grabOffset: number) => void;
    onDragEnd: () => void;
    onDelete: () => void;
    /** How often the enclosing frame repeats, shown on the menu entry that removes it. */
    loopRepeatCount?: number;
    /** Drops the enclosing repetition frame; absent when the gate is not in one. */
    onRemoveLoop?: () => void;
    /** Writes the enclosing frame out as literal repetitions; absent when the gate is not in one. */
    onUnrollLoop?: () => void;
    /** Opens the angle editor; only offered on a rotation gate (rx/ry/rz). */
    onEditAngle?: () => void;
    /** Opens loop dialog to add loop */
    onAddLoop?: () => void;
    /** Opens loop dialog to edit loop count */
    onEditLoop?: () => void;
    /** Groups selected operations into a composite */
    onGroup?: () => void;
    /** Whether this gate is currently selected */
    isSelected?: boolean;
    /** Toggles selection on Shift-click */
    onToggleSelect?: () => void;
}

export function ElementaryQuantumGate({
    operation,
    registers,
    flatQubits,
    layerIdx,
    measurementColor = 'var(--classical)',
    isGhost = false,
    isInLoop = false,
    onDragStart,
    onDragEnd,
    onDelete,
    loopRepeatCount,
    onRemoveLoop,
    onUnrollLoop,
    onEditAngle,
    onAddLoop,
    onEditLoop,
    onGroup,
    isSelected = false,
    onToggleSelect,
}: Readonly<ElementaryQuantumGateProps>) {
    const definition = getOperationDefinition(operation.identifier);
    const isDraggingRef = useRef(false);
    const interactivity = isGhost ? 'pointer-events-none' : 'pointer-events-auto';
    const scale = isInLoop ? LOOP_GATE_SCALE : 1;
    const registerNameById = useMemo(
        () => new Map(registers.map((register) => [register.id, register.name])),
        [registers],
    );
    const formatSelector = (selector: { registerId: string; index: number }) =>
        `${registerNameById.get(selector.registerId) ?? selector.registerId}[${selector.index}]`;
    const measurementHints =
        operation.type === 'MEASUREMENT'
            ? operation.targetQubits.map((targetQubit, index) => {
                  const classicBit = operation.classicBits[index];
                  if (!classicBit) return formatSelector(targetQubit);
                  return `${formatSelector(targetQubit)} -> ${formatSelector(classicBit)}`;
              })
            : [];
    const measurementHint = measurementHints.join('\n');

    const angleLabel =
        definition.hasRotationAngle && operation.type === 'ELEMENTARY_QUANTUM_GATE'
            ? formatRotationAngle(operation.rotationAngle)
            : null;

    const { targetYs, controlYs, classicPoints, visualTop, spanHeight } = useMemo(() => {
        const tYs = operation.targetQubits.map((target) => getSelectorVisualY(flatQubits, target));
        const cYs = operation.controlQubits.map((control) => getSelectorVisualY(flatQubits, control));
        const clPoints =
            operation.type === 'MEASUREMENT'
                ? operation.classicBits.map((classicBit) => ({
                      selector: classicBit,
                      y: getSelectorVisualY(flatQubits, classicBit),
                      collapsed: isSelectorCollapsed(flatQubits, classicBit),
                  }))
                : [];
        const allYs = [...tYs, ...cYs, ...clPoints.map((point) => point.y)];
        const visualTop = allYs.length > 0 ? Math.min(...allYs) : 0;
        const visualBottom = allYs.length > 0 ? Math.max(...allYs) : 0;

        return {
            targetYs: tYs,
            controlYs: cYs,
            classicPoints: clPoints,
            visualTop,
            spanHeight: visualBottom - visualTop,
        };
    }, [flatQubits, operation]);

    const handleDragStart = (e: React.DragEvent<HTMLDivElement>) => {
        isDraggingRef.current = true;

        const data: DragData = {
            origin: 'circuit',
            operationIdentifier: operation.identifier,
            id: operation.id,
        };

        e.dataTransfer.setData('text/plain', JSON.stringify(data));
        e.dataTransfer.effectAllowed = 'move';

        // Which wire of this gate the pointer grabbed, so the box can stay under the cursor
        // instead of jumping so that its top wire lands there.
        const bounds = e.currentTarget.getBoundingClientRect();
        const grabOffset = Math.floor((e.clientY - bounds.top) / QUBIT_HEIGHT);

        // Use setTimeout to ensure the browser captures the element as the "drag image"
        // before React potentially re-renders or hides it.
        setTimeout(() => onDragStart?.(definition.totalSize, grabOffset), 0);
    };

    const handleDragEnd = () => {
        onDragEnd?.();
        setTimeout(() => {
            isDraggingRef.current = false;
        }, 100);
    };

    // Actual action, decoupled from the event so mouse and keyboard handlers can each keep their own correctly-typed
    // event signature.
    const activate = (withShift: boolean) => {
        if (isDraggingRef.current || isGhost) return;
        if (withShift) {
            onToggleSelect?.();
            return;
        }
        onDelete?.();
    };

    const handleClick = (e: React.MouseEvent) => {
        e.stopPropagation();
        activate(e.shiftKey);
    };

    const handleKeyDown = (e: React.KeyboardEvent) => {
        if (e.key === 'Enter' || e.key === ' ') {
            e.preventDefault();
            e.stopPropagation();
            activate(e.shiftKey);
        }
    };

    const gate = (
        <div
            data-gate
            draggable={!isGhost}
            onDragStart={handleDragStart}
            onDragEnd={handleDragEnd}
            onClick={handleClick}
            onKeyDown={handleKeyDown}
            role={isGhost ? undefined : 'button'}
            tabIndex={isGhost ? undefined : 0}
            aria-label={isGhost ? undefined : (definition.label ?? String(operation.identifier))}
            className={`absolute z-30 flex flex-col items-center group pointer-events-none ${isGhost ? 'opacity-50' : ''}`}
            style={{
                top: visualTop,
                left: layerIdx * CELL_WIDTH,
                width: CELL_WIDTH,
                height: spanHeight + QUBIT_HEIGHT,
            }}
        >
            {targetYs.length + controlYs.length > 1 && operation.type !== 'MEASUREMENT' && (
                <div
                    className={`
                    absolute left-1/2 -translate-x-1/2 w-2
                    ${interactivity} cursor-grab active:cursor-grabbing`}
                    style={{
                        top: QUBIT_HEIGHT / 2,
                        bottom: QUBIT_HEIGHT / 2,
                    }}
                >
                    <div
                        className="
                            absolute left-1/2 -translate-x-1/2 h-full w-[2px]
                            bg-bg-light border-border
                            group-hover:brightness-90 dark:group-hover:brightness-125 transition-colors"
                        style={{ backgroundColor: definition.color }}
                    />
                </div>
            )}

            {controlYs.map((y, idx) => (
                <ControlPoint
                    key={`control-${getSelectorKey(operation.controlQubits[idx])}`}
                    relativeY={y - visualTop}
                    definition={definition}
                    interactivity={interactivity}
                    scale={scale}
                    isSelected={isSelected}
                />
            ))}

            {targetYs.map((y, idx) => (
                <TargetPoint
                    key={`target-${getSelectorKey(operation.targetQubits[idx])}`}
                    relativeY={y - visualTop}
                    definition={definition}
                    isSWAP={operation.identifier === 'SWAP'}
                    accentColor={operation.type === 'MEASUREMENT' ? measurementColor : undefined}
                    title={operation.type === 'MEASUREMENT' ? (measurementHints[idx] ?? measurementHint) : undefined}
                    angleLabel={angleLabel}
                    interactivity={interactivity}
                    scale={scale}
                    isSelected={isSelected}
                />
            ))}

            {operation.type === 'MEASUREMENT' &&
                classicPoints.map((point, idx) =>
                    point.collapsed ? null : (
                        <ClassicBitTargetPoint
                            key={`classic-${getSelectorKey(point.selector)}`}
                            relativeY={point.y - visualTop}
                            title={measurementHints[idx] ?? measurementHint}
                            color={measurementColor}
                            interactivity={interactivity}
                        />
                    ),
                )}
        </div>
    );

    // Only a rotation gate has an angle to edit; everything else would get a menu entry that does
    // not apply to it. The gate decides this itself because it already holds the definition.
    const canEditAngle = definition.hasRotationAngle && onEditAngle !== undefined;

    const hasContextMenu = Boolean(
        canEditAngle || onRemoveLoop || onUnrollLoop || onAddLoop || onEditLoop || onGroup || onDelete,
    );
    if (!hasContextMenu) return gate;

    return (
        <ContextMenu>
            <ContextMenuTrigger asChild disabled={isGhost}>
                {gate}
            </ContextMenuTrigger>
            <ContextMenuContent>
                {canEditAngle && <ContextMenuItem onSelect={onEditAngle}>Change angle…</ContextMenuItem>}
                {onGroup && <ContextMenuItem onSelect={onGroup}>Group…</ContextMenuItem>}
                {onAddLoop && <ContextMenuItem onSelect={onAddLoop}>Add loop…</ContextMenuItem>}
                {onEditLoop && <ContextMenuItem onSelect={onEditLoop}>Edit loop ×{loopRepeatCount}…</ContextMenuItem>}
                {onUnrollLoop && <ContextMenuItem onSelect={onUnrollLoop}>Unroll ×{loopRepeatCount}</ContextMenuItem>}
                {onRemoveLoop && (
                    <ContextMenuItem onSelect={onRemoveLoop}>Remove loop ×{loopRepeatCount}</ContextMenuItem>
                )}
                {onDelete && (
                    <ContextMenuItem variant="destructive" onSelect={onDelete}>
                        Delete
                    </ContextMenuItem>
                )}
            </ContextMenuContent>
        </ContextMenu>
    );
}

function ClassicBitTargetPoint({
    relativeY,
    title,
    color,
    interactivity,
}: Readonly<{ relativeY: number; title?: string; color: string; interactivity: string }>) {
    return (
        <div
            className="absolute inset-x-0 z-20 flex items-center justify-center pointer-events-none"
            style={{ top: relativeY, height: QUBIT_HEIGHT }}
            title={title}
            aria-label={title}
        >
            <div
                className={`
                    size-3 rounded-full border-2 border-bg-subtle
                    ${interactivity} cursor-grab active:cursor-grabbing`}
                title={title}
                aria-label={title}
                style={{
                    backgroundColor: color,
                    boxShadow: `0 0 0 1px var(--text-muted), 0 0 0 5px var(--bg-subtle)`,
                }}
            />
        </div>
    );
}

function ControlPoint({
    relativeY,
    definition,
    interactivity,
    scale,
    isSelected = false,
}: Readonly<{
    relativeY: number;
    definition: OperationDefinition;
    interactivity: string;
    scale: number;
    isSelected?: boolean;
}>) {
    const size: number = 12 * scale;
    return (
        <div
            className={`
                absolute left-1/2 z-20 -translate-x-1/2 rounded-full
                bg-bg-light border-border
                ${interactivity} cursor-grab active:cursor-grabbing
                group-hover:brightness-90 dark:group-hover:brightness-125 transition-colors`}
            style={{
                backgroundColor: definition.color,
                top: relativeY + QUBIT_HEIGHT / 2 - size / 2,
                width: `${size}px`,
                height: `${size}px`,
                boxShadow: isSelected ? SELECTION_SHADOW : undefined,
            }}
        />
    );
}

/** The glyph inside a gate box: a component icon, or its text, stacked over a rotation angle if there is one. */
function GateIcon({
    definition,
    angleLabel,
}: Readonly<{ definition: OperationDefinition; angleLabel?: string | null }>) {
    if (definition.icon.type === 'component') {
        const ComponentIcon = definition.icon.component;
        return <ComponentIcon className="size-4 stroke-4" />;
    }
    if (angleLabel) {
        return (
            <div className="flex flex-col items-center justify-center leading-none">
                <span style={{ fontSize: '12px' }}>{definition.icon.text}</span>
                <span style={{ fontSize: '9px' }} className="font-semibold opacity-90">
                    {angleLabel}
                </span>
            </div>
        );
    }
    return <TextIcon text={definition.icon.text} />;
}

function TargetPoint({
    relativeY,
    definition,
    isSWAP,
    accentColor,
    title,
    angleLabel,
    interactivity,
    scale,
    isSelected = false,
}: Readonly<{
    relativeY: number;
    definition: OperationDefinition;
    isSWAP: boolean;
    accentColor?: string;
    title?: string;
    angleLabel?: string | null;
    interactivity: string;
    scale: number;
    isSelected?: boolean;
}>) {
    // Scaled rather than resized: a transform leaves the grid geometry alone, so a gate inside a
    // repetition frame keeps sitting exactly on its wire and in its column. Composed with the
    // measurement's own nudge, which would otherwise be overwritten.
    const transform =
        [definition.type === 'MEASUREMENT' ? 'translateY(1px)' : null, scale === 1 ? null : `scale(${scale})`]
            .filter(Boolean)
            .join(' ') || undefined;
    // Selection wins over the measurement accent, so the two are resolved in order rather than nested.
    const selectionShadow = isSelected ? SELECTION_SHADOW : undefined;
    const accentShadow = accentColor ? `0 0 0 3px ${accentColor}` : undefined;

    // A SWAP is drawn as a bare glyph: the gate's colour becomes its ink instead of its fill, and it
    // carries no accent ring.
    const boxStyle: React.CSSProperties = isSWAP
        ? {
              backgroundColor: 'transparent',
              color: definition.color,
              transform,
              boxShadow: selectionShadow,
          }
        : {
              backgroundColor: definition.color,
              color: 'var(--bg-dark)',
              transform,
              boxShadow: selectionShadow ?? accentShadow,
              ...(angleLabel ? { padding: '2px 3px' } : {}),
          };

    return (
        <div
            className="absolute inset-x-0 z-20 flex items-center justify-center pointer-events-none"
            style={{ top: relativeY, height: QUBIT_HEIGHT }}
            title={title}
            aria-label={title}
        >
            <div
                className={`
                    ${definition.formClass}
                    flex items-center justify-center
                    ${interactivity} cursor-grab active:cursor-grabbing
                    group-hover:brightness-90 dark:group-hover:brightness-125 transition-colors
                    ${isSWAP ? '' : styles.quantumOperation}`}
                title={title}
                aria-label={title}
                style={boxStyle}
            >
                <GateIcon definition={definition} angleLabel={angleLabel} />
            </div>
        </div>
    );
}
