OPENQASM 3.0;
include "stdgates.inc";

// UQTF template: hhl (minimal slice)
// state-prep (uniform) + QPE fragment + controlled rotation

qubit[1] b;
qubit[2] phase_reg;
qubit[1] a;

// state preparation of |b> (uniform demonstrator)
h b[0];

// QPE fragment (uniform on phase + controlled phase)
h phase_reg[0];
h phase_reg[1];
cp(pi/2) phase_reg[0], b[0];
cp(pi)   phase_reg[1], b[0];

// inverse QFT fragment
h phase_reg[1];
cp(-pi/2) phase_reg[0], phase_reg[1];
h phase_reg[0];
swap phase_reg[0], phase_reg[1];

// controlled rotation (fixed angle)
ry(0.5) a[0];
