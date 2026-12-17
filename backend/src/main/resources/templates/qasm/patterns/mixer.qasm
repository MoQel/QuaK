OPENQASM 3.0;
include "stdgates.inc";

// UQTF template: mixer (n=2, beta=0.5)
// Delegates to transverse-mixer

qubit[2] q;

rx(1.0) q[0];
rx(1.0) q[1];
