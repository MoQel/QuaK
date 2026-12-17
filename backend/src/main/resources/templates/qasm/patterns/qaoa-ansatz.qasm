OPENQASM 3.0;
include "stdgates.inc";

// UQTF template: qaoa-ansatz (n=2, p=1, fixed params)
// uniform + cost + mixer

qubit[2] q;

// uniform superposition
h q[0];
h q[1];

// cost (ZZ)
cx q[0], q[1];
rz(1.0) q[1];
cx q[0], q[1];

// mixer
rx(1.0) q[0];
rx(1.0) q[1];
