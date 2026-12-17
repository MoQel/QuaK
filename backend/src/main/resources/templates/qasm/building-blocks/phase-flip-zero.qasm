OPENQASM 3.0;
include "stdgates.inc";

// UQTF building block: phase-flip-zero (n=2)
// Phase flip on |00>

qubit[2] q;

x q[0];
x q[1];
cz q[0], q[1];
x q[0];
x q[1];
