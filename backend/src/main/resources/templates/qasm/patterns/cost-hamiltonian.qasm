OPENQASM 3.0;
include "stdgates.inc";

// UQTF template: cost-hamiltonian (demonstrator, gamma=0.5)
// Single ZZ term

qubit[2] q;

cx q[0], q[1];
rz(1.0) q[1];
cx q[0], q[1];
