OPENQASM 3.0;
include "stdgates.inc";

// UQTF template: uqtf.state-preparation.uniform-superposition
// Precondition: q in |0>^n
// Postcondition: q in |+>^n
// Parameter n is the number of qubits (example uses n=3)

qubit[3] q;

for int i in [0:2] {
  h q[i];
}
