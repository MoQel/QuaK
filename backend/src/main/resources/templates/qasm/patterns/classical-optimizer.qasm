OPENQASM 3.0;
include "stdgates.inc";

// UQTF template: classical-optimizer (quantum measurement fragment)
qubit[2] q;
bit[2] c;
measure q[0] -> c[0];
measure q[1] -> c[1];
