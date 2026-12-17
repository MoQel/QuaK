OPENQASM 3.0;
include "stdgates.inc";

// UQTF template: shor (minimal slice)
// uniform on exponent + placeholder modexp + QPE fragment

qubit[2] x;
qubit[2] y;

// uniform superposition on exponent
h x[0];
h x[1];

// modular exponentiation placeholder
// (real circuit would compute a^x mod N into y)

// QPE-style controlled phases (demonstrator)
cp(pi/2) x[0], y[0];
cp(pi)   x[1], y[0];

// inverse QFT fragment on x
h x[1];
cp(-pi/2) x[0], x[1];
h x[0];
swap x[0], x[1];
