OPENQASM 3.0;
include "stdgates.inc";

// UQTF template: uqtf.phase-estimation.qpe
// Minimal demonstrator: 2-bit phase estimation of a simple phase gate
// (full controlled U powers and inverse QFT abbreviated for a runnable example)

qubit[2] phase_reg;
qubit[1] system;

// Prepare system in an eigenstate (here |1>)
x system[0];

// Uniform superposition on phase register
h phase_reg[0];
h phase_reg[1];

// Controlled U powers (example: controlled phase)
// U = P(π/2) on system, controlled by phase bits
cp(pi/2) phase_reg[0], system[0];
cp(pi)   phase_reg[1], system[0];

// Inverse QFT on phase (2 qubits)
h phase_reg[1];
cp(-pi/2) phase_reg[0], phase_reg[1];
h phase_reg[0];
swap phase_reg[0], phase_reg[1];
