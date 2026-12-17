OPENQASM 3.0;
include "stdgates.inc";

// UQTF template: entanglement-creation (Bell pair)
qubit[1] q0;
qubit[1] q1;

h q0[0];
cx q0[0], q1[0];
