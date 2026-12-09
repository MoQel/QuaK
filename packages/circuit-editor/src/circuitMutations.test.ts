import { describe, expect, it } from 'vitest';
import {
    CircuitResponse,
    ElementaryQuantumGateDto,
    RegisterResponse,
    REGISTER_TYPE_CLASSIC,
    REGISTER_TYPE_QUANTUM,
} from '@quak/circuit-core';
import { createCircuitMutations } from './circuitMutations.ts';

const quantum = (id: string, name: string, numberOfQubits: number): RegisterResponse => ({
    id,
    name,
    type: REGISTER_TYPE_QUANTUM,
    numberOfQubits,
});

const classic = (id: string, name: string, numberOfBits: number): RegisterResponse => ({
    id,
    name,
    type: REGISTER_TYPE_CLASSIC,
    numberOfBits,
});

const hadamard: ElementaryQuantumGateDto = {
    id: 'g1',
    type: 'ELEMENTARY_QUANTUM_GATE',
    identifier: 'h',
    inverseForm: false,
    targetQubits: [{ registerId: 'r1', index: 0 }],
    controlQubits: [],
    rotationAngle: 0,
};

const circuitOf = (registers: RegisterResponse[]): CircuitResponse => ({ id: 'c1', registers, layers: [] });

/** Runs a mutation and returns the circuit it produced. */
function apply(circuit: CircuitResponse, mutate: (m: ReturnType<typeof createCircuitMutations>) => void) {
    let next: CircuitResponse | undefined = circuit;
    mutate(
        createCircuitMutations(circuit, (action) => {
            next = typeof action === 'function' ? action(next) : action;
        }),
    );
    return next;
}

describe('addQubit', () => {
    it('grows the last quantum register', () => {
        const circuit = circuitOf([quantum('r1', 'q', 2), quantum('r2', 'a', 1), classic('r3', 'c', 2)]);

        const result = apply(circuit, (m) => m.addQubit());

        expect(result?.registers).toEqual([quantum('r1', 'q', 2), quantum('r2', 'a', 2), classic('r3', 'c', 2)]);
    });

    it('creates a register q with one qubit when the circuit has no quantum register', () => {
        const result = apply(circuitOf([]), (m) => m.addQubit());

        expect(result?.registers).toEqual([
            expect.objectContaining({ name: 'q', type: REGISTER_TYPE_QUANTUM, numberOfQubits: 1 }),
        ]);
    });

    it('picks a free name when a classical register already uses q', () => {
        const circuit = circuitOf([classic('r1', 'q', 1), classic('r2', 'q1', 1)]);

        const result = apply(circuit, (m) => m.addQubit());

        expect(result?.registers.at(-1)).toEqual(
            expect.objectContaining({ name: 'q2', type: REGISTER_TYPE_QUANTUM, numberOfQubits: 1 }),
        );
    });
});

describe('resetCircuit', () => {
    it('removes all registers, operations and loop blocks', () => {
        const circuit: CircuitResponse = {
            id: 'c1',
            registers: [quantum('r1', 'q', 2), classic('r2', 'c', 1)],
            layers: [{ quantumOperations: [hadamard] }],
            loopBlocks: [{ id: 'l1', repeatCount: 2, operationIds: ['g1'] }],
        };

        const result = apply(circuit, (m) => m.resetCircuit());

        expect(result).toEqual({ id: 'c1', registers: [], layers: [], loopBlocks: [] });
    });
});
