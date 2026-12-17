OPENQASM 3.0;
include "stdgates.inc";

// UQTF building block: controlled-ry-eigenvalue (fixed angle demonstrator)
// Full version would condition on a phase register

qubit[1] a;

ry(0.5) a[0];
