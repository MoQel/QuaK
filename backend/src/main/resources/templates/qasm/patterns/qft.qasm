OPENQASM 3.0;
include "stdgates.inc";

// UQTF template: QFT (n=3, forward)
// Hadamards + controlled phases + bit reversal

qubit[3] q;

h q[0];
cp(pi/2) q[1], q[0];
cp(pi/4) q[2], q[0];
h q[1];
cp(pi/2) q[2], q[1];
h q[2];

// bit reversal
swap q[0], q[2];
