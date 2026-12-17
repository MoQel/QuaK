OPENQASM 3.0;
include "stdgates.inc";

// UQTF template: register-initialization (n=2, target |10>)
qubit[2] q;
reset q;
x q[0];
