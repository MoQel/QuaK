OPENQASM 3.0;
include "stdgates.inc";

// UQTF building block: boolean-oracle (n=2, marks |11>)
// Phase flip on the marked state

qubit[2] q;

// no X needed for |11>
cz q[0], q[1];
