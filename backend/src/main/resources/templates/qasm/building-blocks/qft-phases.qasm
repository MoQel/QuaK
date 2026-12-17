OPENQASM 3.0;
include "stdgates.inc";

// UQTF building block: qft-phases (n=3)
// Controlled phase ladder

qubit[3] q;

cp(pi/2) q[1], q[0];
cp(pi/4) q[2], q[0];
cp(pi/2) q[2], q[1];
