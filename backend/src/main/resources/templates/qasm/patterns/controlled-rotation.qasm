OPENQASM 3.0;
include "stdgates.inc";

// UQTF template: controlled-rotation (demonstrator)
// Fixed-angle Ry (full version conditions on phase register)

qubit[1] a;

ry(0.5) a[0];
