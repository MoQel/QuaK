OPENQASM 3.0;
include "stdgates.inc";

// UQTF template: controlled-unitary (example)
qubit[1] c;
qubit[1] t;
cp(pi/2) c[0], t[0];
