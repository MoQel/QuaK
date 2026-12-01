/**
 * This package implements the Qrisp meta-model proposed by Bock et al. (2025), "Designing a
 * Meta-Model for the Eclipse Qrisp eDSL for High-Level Quantum Programming", as the model behind
 * QuaK's Qrisp text editor and node graph editor.
 *
 * <p>The paper models Qrisp at <em>runtime</em> (compiled circuits, physical qubits, sessions that
 * merge). Both editors need the <em>program as written</em>. The implementation therefore keeps the
 * paper's concepts but stores them in the order and form the user wrote them, and leaves out
 * everything that only exists while a program runs.
 *
 * <p><b>Implemented:</b>
 * <ul>
 *   <li>{@code QuantumVariable} (paper section 4.2), with qubits referenced as
 *       {@code QubitReference(variableId, index)}</li>
 *   <li>{@code QuantumSession} (section 4.3), as one implicit session per program</li>
 *   <li>Gate application: {@code Instruction} with the gate set {@code QrispGate} (section 4.1)</li>
 *   <li>Classical constants ({@code ClassicalConstant}) and values that are a number or a constant
 *       ({@code Value}). These are not part of the paper; they cover the Python parts of a program
 *       that the agreed Qrisp subset needs.</li>
 * </ul>
 *
 * <p><b>Not included yet (planned):</b>
 * <ul>
 *   <li>Data types {@code QuantumFloat}, {@code QuantumBool}, initialization and arithmetic (F11)</li>
 *   <li>Quantum environments: control, inversion, conjugation (F12)</li>
 *   <li>Function definitions and calls (F15)</li>
 *   <li>Further data types, data structures, environments and quantum loops (F16–F18)</li>
 * </ul>
 *
 * <p><b>Not included or implemented differently due to implementation decisions:</b>
 * <ul>
 *   <li>{@code QuantumSession} is modelled, but sessions only matter once programs are simulated.
 *       For now every program has exactly one implicit session.
 *       Explicit sessions ({@code qs = QuantumSession()}) can be added later as a
 *       statement type. Session merging and {@code env_stack} are runtime behaviour and are not
 *       modelled.</li>
 *   <li>A {@code QrispProgram} holds its statements (constants, variable declarations, gates) in the
 *       order they are written, and processes them from top to bottom.
 *       The paper's {@code QuantumSession} instead keeps its variables ({@code qv}) and its
 *       compiled instructions ({@code data}, inherited from {@code QuantumCircuit}) in separate
 *       lists. But keeping one list preserves Python's meaning: a variable <em>is</em> its declaration
 *       statement, and assigning a name again is a new statement, so a redefined variable keeps
 *       its place and every gate still refers to the variable it meant.</li>
 *   <li>The paper's {@code data} holds compiled instructions, where one line of Qrisp code can become
 *       many gates. Here, one statement is one line of code.</li>
 *   <li>Using {@code QubitReference(variableId, index)} instead of {@code Qubit} objects.
 *       So gates refer to qubits as {@code QubitReference(variableId, index)}, where a missing index
 *       means the whole variable. This mirrors {@code ElementSelector(registerId, index)} in QuaK's circuit model.</li>
 *   <li> Using gate subset in {@code QrispGate}.
 *       The paper's {@code Operation} describes a kind of gate. Here it is a fixed list of the gates,
 *       the same ones {@code QrispCodeGenerator} writes for the circuit editor.</li>
 *   <li>{@code Instruction} keeps control and target qubits in two lists instead of one
 *       {@code qubits} list, following QuaK's circuit model.</li>
 *   <li>{@code QuantumCircuit} and {@code Clbit} are not modelled.
 *       \todo: Mapping Qrisp programs to circuits useing QuaK's existing {@code QuantumCircuit} (F110)</li>
 *   <li>The following methods from the paper will not be implemented:
 *       {@code append}, {@code inverse}, {@code get_measurement}), as they describe runtime behaviour.</li>
 *   <li>Constructors only reject impossible objects (e.g. a value that is both a number and a
 *       constant).
 *       All other rules (does a variable exist, is an index in range, may a name be used
 *       here) are checked by the validator, so that all errors can be reported at once and not only the first one.</li>
 * </ul>
 *
 * <p>Reference: S. Bock, R. Seidel, M. Petrič, N. Tcholtchev, A. Hoffmann, N. Porges, "Designing a
 * Meta-Model for the Eclipse Qrisp eDSL for High-Level Quantum Programming", in Proceedings of the
 * 13th International Conference on Model-Based Software and Systems Engineering (MODELSWARD 2025),
 * pp. 27–39, 2025.
 *
 * @see <a href="https://doi.org/10.5220/0013121000003896">DOI: 10.5220/0013121000003896</a>
 */
package edu.kit.quak.core.qrisp;
