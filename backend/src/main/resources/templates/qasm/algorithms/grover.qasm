OPENQASM 3.0;
include "stdgates.inc";

// UQTF template: uqtf.search.grover
// Concrete composition example (n=2, one marked state |11>, 1 iteration)
// Corresponds to calling:
//   uniform-superposition → phase-oracle → diffusion

qubit[2] q;

// 1. Uniform superposition (uqtf.state-preparation.uniform-superposition)
h q[0];
h q[1];

// 2. Phase oracle for |11> (uqtf.oracle.phase-oracle)
cz q[0], q[1];

// 3. Diffusion (uqtf.amplification.diffusion)
//    = H⊗n · phase-flip-|0> · H⊗n
h q[0];
h q[1];
x q[0];
x q[1];
cz q[0], q[1];
x q[0];
x q[1];
h q[0];
h q[1];
