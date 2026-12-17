OPENQASM 3.0;
include "stdgates.inc";

// UQTF building block: transverse-mixer (n=2, beta=0.5)
// Rx layer

qubit[2] q;

rx(1.0) q[0];
rx(1.0) q[1];
