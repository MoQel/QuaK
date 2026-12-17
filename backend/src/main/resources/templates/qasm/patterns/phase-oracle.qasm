OPENQASM 3.0;
include "stdgates.inc";

// UQTF template: uqtf.oracle.phase-oracle
// Example: phase oracle for a single marked state |101> on 3 qubits
// (concrete f must be supplied; this is a demonstrator)

qubit[3] q;

// Phase flip on |101>
// Equivalent to controlled Z pattern for the marked basis state
x q[1];          // flip the 0-bit so that the target becomes all 1s for multi controlled phase
ccz q[0], q[1], q[2];
x q[1];          // uncompute
