OPENQASM 3.0;
include "stdgates.inc";

// UQTF building block: controlled-unitary-power
// Example: controlled phase gate (k=1 → angle pi/2)

qubit[1] c;
qubit[1] t;

cp(pi/2) c[0], t[0];
