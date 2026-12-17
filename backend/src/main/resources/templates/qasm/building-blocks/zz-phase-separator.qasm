OPENQASM 3.0;
include "stdgates.inc";

// UQTF building block: zz-phase-separator (gamma=0.5)
// CNOT - Rz - CNOT

qubit[1] q0;
qubit[1] q1;

cx q0[0], q1[0];
rz(1.0) q1[0];
cx q0[0], q1[0];
