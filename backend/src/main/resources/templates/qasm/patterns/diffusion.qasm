OPENQASM 3.0;
include "stdgates.inc";

// UQTF template: uqtf.amplification.diffusion
// Diffusion operator (inversion about the mean) for n=2
// = H⊗n · (phase flip on |0...0|) · H⊗n

qubit[2] q;

// Uniform superposition
h q[0];
h q[1];

// Phase flip on |00> (X · CZ · X)
x q[0];
x q[1];
cz q[0], q[1];
x q[0];
x q[1];

// Uniform superposition again
h q[0];
h q[1];
