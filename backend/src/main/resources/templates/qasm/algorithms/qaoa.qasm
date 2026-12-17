OPENQASM 3.0;
include "stdgates.inc";

// UQTF template: full QAOA (one evaluation step)
// ansatz (uniform + cost + mixer) + measurement

qubit[2] q;
bit[2] c;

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

// measurement
measure q[0] -> c[0];
measure q[1] -> c[1];
