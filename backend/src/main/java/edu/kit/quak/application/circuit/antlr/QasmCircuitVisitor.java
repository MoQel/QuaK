package edu.kit.quak.application.circuit.antlr;

import edu.kit.quak.application.circuit.exceptions.QasmParseException;
import edu.kit.quak.application.circuit.ports.out.QasmIncludeLoader;
import edu.kit.quak.application.circuit.ports.out.QasmSource;
import edu.kit.quak.core.circuit.model.LoopBlock;
import edu.kit.quak.core.circuit.model.QuantumCircuit;
import edu.kit.quak.core.circuit.model.gate.GateDefinition;
import edu.kit.quak.core.circuit.model.layer.Layer;
import edu.kit.quak.core.circuit.model.layer.operation.CompositeQuantumGate;
import edu.kit.quak.core.circuit.model.layer.operation.ElementSelector;
import edu.kit.quak.core.circuit.model.layer.operation.ElementaryQuantumGate;
import edu.kit.quak.core.circuit.model.layer.operation.Measurement;
import edu.kit.quak.core.circuit.model.layer.operation.QuantumOperation;
import edu.kit.quak.core.circuit.model.layer.operation.SubcircuitOperation;
import edu.kit.quak.core.circuit.model.layer.operation.library.QuantumOperationLibrary;
import edu.kit.quak.core.circuit.model.register.ClassicRegister;
import edu.kit.quak.core.circuit.model.register.QuantumRegister;
import edu.kit.quak.core.circuit.model.register.Register;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.tree.TerminalNode;

public class QasmCircuitVisitor extends OpenQASM3ParserBaseVisitor<Void> {

    /**
     * Upper bound on the total number of loop-body executions (across all loops, including
     * nesting) so a `for int i in [0:1000000]` cannot flood the circuit with operations.
     */
    private static final int MAX_LOOP_ITERATIONS = 1000;

    /** Upper bound on the operations produced by expanding loops and gate calls. */
    private static final int MAX_OPERATIONS = 2000;

    /** Upper bounds on include expansion, guarding against deep or fanned-out include graphs. */
    private static final int MAX_INCLUDE_DEPTH = 8;

    private static final int MAX_INCLUDES = 32;

    /**
     * Includes that are satisfied by the built-in gate library and therefore resolve to nothing.
     * `stdgates.inc` (OpenQASM 3) and `qelib1.inc` (OpenQASM 2) define exactly the elementary gates
     * {@link QuantumOperationLibrary} already provides.
     */
    private static final Set<String> STANDARD_LIBRARIES = Set.of("stdgates.inc", "qelib1.inc");

    /** The built-in include names, listed in error messages so the user sees what needs no file. */
    private static final String STANDARD_LIBRARY_LIST = STANDARD_LIBRARIES.stream().sorted().collect(Collectors.joining("', '"));

    private static final String SLICE_START = " slice start";

    private static final String SLICE_STOP = " slice stop";

    // Transient content-only circuit: it carries no identity (id/projectId/fileId) because only
    // its registers and layers are returned to the client. Registers are created from the qubit
    // declarations found in the code.
    private final QuantumCircuit circuit = QuantumCircuit.builder().registers(new ArrayList<>()).layers(new ArrayList<>()).build();

    /** Gate names declared with a @composition annotation, mapped to the circuit they stand for. */
    private final Map<String, String> subcircuitsByGateName = new HashMap<>();

    /** File or circuit display names declared with a @composition annotation. */
    private final Map<String, String> subcircuitNamesByGateName = new HashMap<>();

    /** Mapped subcircuit qubit indices declared in gate parameter names (e.g. q1, q2 -> [1, 2]). */
    private final Map<String, List<Integer>> subcircuitQubitIndicesByGateName = new HashMap<>();

    /** Circuit id from the @composition annotation just read, consumed by the gate declaration after it. */
    private String pendingSubcircuitId = null;

    /** Circuit name from the @composition annotation just read, consumed by the gate declaration after it. */
    private String pendingSubcircuitName = null;

    /** Whether an unconsumed @composition annotation was encountered before a gate declaration. */
    private boolean pendingComposition = false;
    private final QasmExpressionEvaluator evaluator = new QasmExpressionEvaluator();

    /** Parsed `gate` declarations by name, turned into a {@link GateDefinition} on first call. */
    private final Map<String, OpenQASM3Parser.GateStatementContext> gateDefinitions = new HashMap<>();

    /** Built definitions, keyed by gate name plus arguments (a parametrized gate differs per call). */
    private final Map<String, GateDefinition> definitionCache = new HashMap<>();

    /** The gate definition whose body is currently being built, or null when emitting into the circuit. */
    private GateDefinition definitionUnderConstruction = null;

    /** Call chain of the gates currently being inlined, used to detect recursion. */
    private final List<String> gateCallStack = new ArrayList<>();

    /**
     * Formal qubit parameters of the gate body currently being inlined, or null at top level.
     * Inside a body only these names are visible, so a formal named `a` shadows a register `a`.
     */
    private Map<String, ElementSelector> qubitBindings = null;

    private int unrolledIterations = 0;

    private int emittedOperations = 0;

    /**
     * What the loop iterations currently being unrolled have produced, innermost last.
     *
     * <p>A loop has to know exactly which operations its body emitted in order to compare its
     * iterations, and the circuit is no help there: {@link QuantumCircuit#addQuantumOperation}
     * reschedules on every insert, so "the last few operations" is not a thing one can read back
     * afterwards. Recording them on the way out is. The stack is for nested loops: an inner loop
     * captures into its own frame and, once it has decided what survives, hands that up to the
     * enclosing iteration — otherwise the outer loop would compare iterations it cannot see into.
     */
    private final Deque<LoopCapture> loopCaptures = new ArrayDeque<>();

    /** Operations and repetition frames one loop iteration produced. */
    private record LoopCapture(List<QuantumOperation> operations, List<LoopBlock> loopBlocks) {
        LoopCapture() {
            this(new ArrayList<>(), new ArrayList<>());
        }
    }

    /** Loads the files pulled in by `include` statements, already bound to the requesting user. */
    private final QasmIncludeLoader includeLoader;

    /**
     * The file whose code is currently being visited. Includes resolve relative to it, so an
     * include inside an included file is relative to that file rather than to the root.
     */
    private String currentFileId;

    /** The file the parse started from. Not on {@link #includeStack}, but still part of any cycle. */
    private final String rootFileId;

    /** Files currently being included, innermost last; used to detect circular includes. */
    private final List<QasmSource> includeStack = new ArrayList<>();

    private int includeCount = 0;

    public QasmCircuitVisitor() {
        this(null, QasmIncludeLoader.NONE);
    }

    public QasmCircuitVisitor(String rootFileId, QasmIncludeLoader includeLoader) {
        this.rootFileId = rootFileId;
        this.currentFileId = rootFileId;
        this.includeLoader = includeLoader == null ? QasmIncludeLoader.NONE : includeLoader;
    }

    public QuantumCircuit getCircuit() {
        return circuit;
    }

    /**
     * Pulls an included file into the parse, exactly as if its source stood in place of the include
     * statement. That is what makes a gate defined in `bell.qasm` usable from `main.qasm`.
     *
     * <p>Standard-library includes resolve to nothing because their gates are built in. Everything
     * else is looked up in the project; a target that does not exist is an error rather than a
     * silent no-op, since the gate calls that follow would otherwise fail with a confusing
     * "Unsupported gate" further down.
     */
    @Override
    public Void visitIncludeStatement(OpenQASM3Parser.IncludeStatementContext ctx) {
        String path = unquote(ctx.StringLiteral().getText());
        if (STANDARD_LIBRARIES.contains(path.toLowerCase(Locale.ROOT))) {
            return null;
        }

        if (includeStack.size() >= MAX_INCLUDE_DEPTH) {
            throw new QasmParseException("Includes are nested more than %d levels deep.".formatted(MAX_INCLUDE_DEPTH));
        }
        if (++includeCount > MAX_INCLUDES) {
            throw new QasmParseException("Expanding includes exceeded the limit of %d files.".formatted(MAX_INCLUDES));
        }

        QasmSource source = includeLoader
            .load(currentFileId, path)
            .orElseThrow(() ->
                new QasmParseException(
                    "Could not resolve include '%s': no such file in this project. (Only '%s' are built in.)".formatted(
                        path,
                        STANDARD_LIBRARY_LIST
                    )
                )
            );
        rejectCircularInclude(source, path);

        visitIncludedSource(source);
        return null;
    }

    /** Visits an included file's source with the include context switched to that file. */
    private void visitIncludedSource(QasmSource source) {
        String previousFileId = currentFileId;
        currentFileId = source.fileId();
        includeStack.add(source);
        try {
            visit(QasmService.toParseTree(source.code()));
        } catch (QasmParseException ex) {
            // Without the file name the location in the message ("line 3:5") points at the wrong file.
            throw new QasmParseException("In included file '%s': %s".formatted(source.name(), ex.getMessage()), ex);
        } finally {
            includeStack.removeLast();
            currentFileId = previousFileId;
        }
    }

    private void rejectCircularInclude(QasmSource source, String path) {
        // The root file is not on the stack but closes a cycle just the same (a -> b -> a).
        boolean alreadyOpen =
            source.fileId().equals(rootFileId) || includeStack.stream().anyMatch(open -> open.fileId().equals(source.fileId()));
        if (!alreadyOpen) {
            return;
        }
        List<String> chain = new ArrayList<>(includeStack.stream().map(QasmSource::name).toList());
        chain.add(path);
        throw new QasmParseException("Circular include: %s.".formatted(String.join(" -> ", chain)));
    }

    /** Strips the surrounding quotes from an include's string literal. */
    private String unquote(String stringLiteral) {
        if (stringLiteral.length() >= 2) {
            char first = stringLiteral.charAt(0);
            if ((first == '"' || first == '\'') && stringLiteral.charAt(stringLiteral.length() - 1) == first) {
                return stringLiteral.substring(1, stringLiteral.length() - 1);
            }
        }
        return stringLiteral;
    }

    /** The circuit a @composition annotation points at, by id, by name, or both. */
    private record Composition(String circuitId, String circuitName) {}

    @Override
    public Void visitStatement(OpenQASM3Parser.StatementContext ctx) {
        Composition composition = ctx.gateStatement() != null ? compositionOf(ctx) : null;
        if (composition == null) {
            return super.visitStatement(ctx);
        }
        registerSubcircuit(ctx.gateStatement(), composition);
        return null; // Skip statement body of pseudo composite gate
    }

    /** The @composition annotation on this statement, or the one read just before it; null when there is none. */
    private Composition compositionOf(OpenQASM3Parser.StatementContext ctx) {
        for (var ann : ctx.annotation()) {
            String kw = ann.AnnotationKeyword() != null ? ann.AnnotationKeyword().getText() : "";
            if (kw.equalsIgnoreCase("@composition")) {
                String rem = ann.RemainingLineContent() != null ? ann.RemainingLineContent().getText().trim() : "";
                return new Composition(parseCircuitIdFromAnnotation(rem), parseCircuitNameFromAnnotation(rem));
            }
        }
        if (!pendingComposition) {
            return null;
        }
        Composition pending = new Composition(pendingSubcircuitId, pendingSubcircuitName);
        pendingComposition = false;
        pendingSubcircuitId = null;
        pendingSubcircuitName = null;
        return pending;
    }

    private void registerSubcircuit(OpenQASM3Parser.GateStatementContext gateStatement, Composition composition) {
        String gateName = gateStatement.Identifier().getText();
        String circuitName = composition.circuitName();
        boolean named = circuitName != null && !circuitName.isBlank();

        String circuitId = composition.circuitId();
        if (circuitId == null && named) {
            circuitId = resolveSubcircuitId(circuitName);
        }
        if (circuitId == null) {
            circuitId = UUID.randomUUID().toString();
        }

        subcircuitsByGateName.put(gateName, circuitId);
        if (named) {
            subcircuitNamesByGateName.put(gateName, circuitName);
        }
        List<Integer> qubitIndices = extractSubcircuitQubitIndices(gateStatement);
        if (!qubitIndices.isEmpty()) {
            subcircuitQubitIndicesByGateName.put(gateName, qubitIndices);
        }
    }

    /** The id of the project circuit with this name, or null outside a project, where none can be looked up. */
    private String resolveSubcircuitId(String circuitName) {
        Optional<String> resolved = includeLoader.resolveCircuitId(currentFileId, circuitName);
        if (resolved.isPresent()) {
            return resolved.get();
        }
        if (currentFileId != null && includeLoader != QasmIncludeLoader.NONE) {
            throw new QasmParseException("Could not resolve subcircuit file '%s': no such file in this project.".formatted(circuitName));
        }
        return null;
    }

    @Override
    public Void visitAnnotation(OpenQASM3Parser.AnnotationContext ctx) {
        String keyword = ctx.AnnotationKeyword() != null ? ctx.AnnotationKeyword().getText() : "";
        if (keyword.equalsIgnoreCase("@composition")) {
            pendingComposition = true;
            String remaining = ctx.RemainingLineContent() != null ? ctx.RemainingLineContent().getText().trim() : "";
            pendingSubcircuitId = parseCircuitIdFromAnnotation(remaining);
            pendingSubcircuitName = parseCircuitNameFromAnnotation(remaining);
        }
        return super.visitAnnotation(ctx);
    }

    private List<Integer> extractSubcircuitQubitIndices(OpenQASM3Parser.GateStatementContext gateStatement) {
        if (gateStatement == null || gateStatement.qubits == null || gateStatement.qubits.Identifier() == null) {
            return List.of();
        }
        List<org.antlr.v4.runtime.tree.TerminalNode> idNodes = gateStatement.qubits.Identifier();
        if (idNodes.isEmpty()) {
            return List.of();
        }
        List<Integer> indices = new ArrayList<>();
        for (var node : idNodes) {
            String name = node.getText();
            int digitsStart = name.length();
            while (digitsStart > 0 && Character.isDigit(name.charAt(digitsStart - 1))) {
                digitsStart--;
            }
            if (digitsStart == name.length()) {
                return List.of();
            }
            indices.add(Integer.parseInt(name.substring(digitsStart)));
        }
        return indices;
    }

    private String parseCircuitNameFromAnnotation(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String trimmed = text.trim();
        int firstQuote = trimmed.indexOf('"');
        int lastQuote = trimmed.lastIndexOf('"');
        if (firstQuote >= 0 && lastQuote > firstQuote) {
            String name = trimmed.substring(firstQuote + 1, lastQuote).trim();
            return name.isEmpty() ? null : name;
        }
        return null;
    }

    private String parseCircuitIdFromAnnotation(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String trimmed = text.trim();
        int lastQuoteIndex = trimmed.lastIndexOf('"');
        if (lastQuoteIndex >= 0) {
            if (lastQuoteIndex + 1 < trimmed.length()) {
                String afterQuote = trimmed.substring(lastQuoteIndex + 1).trim();
                if (!afterQuote.isEmpty()) {
                    return afterQuote;
                }
            }
            return null;
        }
        int lastTokenStart = trimmed.length();
        while (lastTokenStart > 0 && !Character.isWhitespace(trimmed.charAt(lastTokenStart - 1))) {
            lastTokenStart--;
        }
        return trimmed.substring(lastTokenStart);
    }

    @Override
    public Void visitQuantumDeclarationStatement(OpenQASM3Parser.QuantumDeclarationStatementContext ctx) {
        declareQuantumRegister(ctx.Identifier().getText(), ctx.qubitType().designator());
        return null;
    }

    /**
     * OpenQASM 2 style register declarations (`qreg a[4];`, `creg ans[5];`), which the grammar still
     * accepts. Without this handler they parse silently without declaring anything, and the first
     * gate call then fails with a misleading "unknown qubit register".
     */
    @Override
    public Void visitOldStyleDeclarationStatement(OpenQASM3Parser.OldStyleDeclarationStatementContext ctx) {
        if (ctx.QREG() != null) {
            declareQuantumRegister(ctx.Identifier().getText(), ctx.designator());
        } else if (ctx.CREG() != null) {
            declareClassicRegister(ctx.Identifier().getText(), sizeOf(ctx.designator(), "classic register size"));
        }
        return null;
    }

    /** Size of a `[n]` designator, defaulting to 1 when it is absent (`creg c;` is one bit). */
    private int sizeOf(OpenQASM3Parser.DesignatorContext designator, String what) {
        return designator != null ? toIntExact(evaluator.evaluateInt(designator.expression(), what)) : 1;
    }

    /**
     * Declares a classical register, or resizes one already declared under that name.
     *
     * <p>A classical register is where a measurement writes its result, so it has to exist in the
     * circuit before any `measure ... -> c[i]` can refer to it.
     */
    private void declareClassicRegister(String registerName, int size) {
        if (size < 1) {
            throw new QasmParseException("Classic register '%s' must have at least one bit but got %d.".formatted(registerName, size));
        }

        var existingRegister = circuit.getRegisterByName(registerName);
        if (existingRegister.isPresent()) {
            if (existingRegister.get() instanceof ClassicRegister classicRegister) {
                classicRegister.setNumberOfBits(size);
            } else {
                throw new QasmParseException("'%s' is already declared as a qubit register.".formatted(registerName));
            }
        } else {
            circuit.addRegister(new ClassicRegister(registerName, size));
        }
    }

    private void declareQuantumRegister(String registerName, OpenQASM3Parser.DesignatorContext designator) {
        // Default to a single qubit when no [x] designator is given.
        int size = sizeOf(designator, "qubit register size");
        if (size < 1) {
            throw new QasmParseException("Qubit register '%s' must have at least one qubit but got %d.".formatted(registerName, size));
        }

        // Create the register, or resize it if a register with that name already exists.
        var existingRegister = circuit.getRegisterByName(registerName);
        if (existingRegister.isPresent()) {
            if (existingRegister.get() instanceof QuantumRegister quantumRegister) {
                quantumRegister.setNumberOfQubits(size);
            }
        } else {
            circuit.addRegister(new QuantumRegister(registerName, size));
        }
    }

    @Override
    public Void visitGateCallStatement(OpenQASM3Parser.GateCallStatementContext ctx) {
        // GPHASE and other operand-less / non-identifier gate calls have no editor representation.
        if (ctx.Identifier() == null || ctx.gateOperandList() == null) {
            throw new QasmParseException("Unsupported gate call: " + ctx.getText());
        }
        // Ignoring a modifier would silently change the gate's semantics (e.g. `inv @ s` is S†, not S).
        if (ctx.gateModifier() != null && !ctx.gateModifier().isEmpty()) {
            throw new QasmParseException("Gate modifiers ('ctrl @', 'negctrl @', 'inv @', 'pow @') are not supported yet.");
        }

        String gateName = ctx.Identifier().getText();

        // Each operand stands for one or more qubits: `q[0]` for one, `q` for the whole register,
        // `q[0:1]` for a slice. A call mentioning a register applies the gate once per qubit.
        List<List<ElementSelector>> operandSlots = new ArrayList<>();
        for (OpenQASM3Parser.GateOperandContext operand : ctx.gateOperandList().gateOperand()) {
            operandSlots.add(parseOperandSlots(operand));
        }

        List<Double> arguments = new ArrayList<>();
        if (ctx.expressionList() != null) {
            for (OpenQASM3Parser.ExpressionContext argument : ctx.expressionList().expression()) {
                arguments.add(evaluator.evaluate(argument));
            }
        }

        for (List<ElementSelector> operands : broadcast(operandSlots, gateName)) {
            emitGateCall(gateName, operands, arguments);
        }
        return null;
    }

    /**
     * The operand lists of the individual calls a (possibly broadcast) gate call stands for.
     *
     * <p>A gate named on registers applies once per qubit: `h q;` on a two-qubit register is two H
     * gates, and `cx a, b;` pairs them up. Reading only the first qubit instead -- which is what
     * this did before -- produced a circuit quietly missing most of its gates. A single qubit
     * repeats against a register, so `cx a[0], b;` controls every qubit of b from a[0].
     */
    private List<List<ElementSelector>> broadcast(List<List<ElementSelector>> operandSlots, String gateName) {
        int width = 1;
        for (List<ElementSelector> slots : operandSlots) {
            if (slots.size() > 1) {
                if (width > 1 && slots.size() != width) {
                    throw new QasmParseException(
                        "Gate '%s' is called on registers of different sizes (%d and %d); they must match.".formatted(
                            gateName,
                            width,
                            slots.size()
                        )
                    );
                }
                width = slots.size();
            }
        }

        List<List<ElementSelector>> calls = new ArrayList<>();
        for (int i = 0; i < width; i++) {
            List<ElementSelector> operands = new ArrayList<>();
            for (List<ElementSelector> slots : operandSlots) {
                ElementSelector selector = slots.size() == 1 ? slots.getFirst() : slots.get(i);
                // A fresh selector per operation: selectors are mutable and must not be shared.
                operands.add(new ElementSelector(selector.getRegisterId(), selector.getIndex()));
            }
            calls.add(operands);
        }
        return calls;
    }

    /** Emits one gate call on already resolved operands. */
    private void emitGateCall(String gateName, List<ElementSelector> operands, List<Double> arguments) {
        // A subcircuit is declared as a `gate` carrying a @composition annotation, so it also ends up
        // in gateDefinitions. The annotation is the more specific statement and therefore wins: only
        // it names another circuit, while the declaration itself is deliberately empty.
        if (subcircuitsByGateName.containsKey(gateName)) {
            // Through addOperation like every other operation: writing to the circuit directly
            // bypassed the loop capture (a subcircuit in a `for` was unrolled instead of framed),
            // the definition under construction (one inside a `gate` body escaped into the circuit)
            // and the expansion budget.
            List<Integer> qubitIndices = subcircuitQubitIndicesByGateName.get(gateName);
            SubcircuitOperation subcircuit = new SubcircuitOperation(
                false,
                operands,
                null,
                subcircuitsByGateName.get(gateName),
                qubitIndices
            );
            String definitionName = subcircuitNamesByGateName.get(gateName);
            if (definitionName != null && !definitionName.isBlank()) {
                subcircuit.setDefinitionName(definitionName);
            }
            addOperation(subcircuit);
            return;
        }

        OpenQASM3Parser.GateStatementContext customGate = gateDefinitions.get(gateName);
        if (customGate != null) {
            // A user-defined gate stays one operation instead of being expanded, so the editor can
            // draw it as a box. Its contents remain reachable via the definition.
            addOperation(new CompositeQuantumGate(resolveDefinition(gateName, customGate, arguments), false, operands));
            return;
        }

        QuantumOperationLibrary operationType = resolveGate(gateName);

        // Split operands into controls and targets via the gate definition (QASM lists controls first).
        int controlCount = operationType.getDefinition().getControlQubits();
        int targetCount = operationType.getDefinition().getTargetQubits();
        if (operands.size() != controlCount + targetCount) {
            throw new QasmParseException(
                "Gate '%s' expects %d qubit(s) but got %d.".formatted(gateName, controlCount + targetCount, operands.size())
            );
        }
        List<ElementSelector> controlQubits = new ArrayList<>(operands.subList(0, controlCount));
        List<ElementSelector> targetQubits = new ArrayList<>(operands.subList(controlCount, operands.size()));

        // Rotation angle from the gate parameters, e.g. the "pi/2" in "rx(pi/2) q[0]".
        double rotationAngle = arguments.isEmpty() ? 0.0 : arguments.getFirst();

        addOperation(new ElementaryQuantumGate(operationType, false, targetQubits, controlQubits, rotationAngle));
    }

    /**
     * Records a custom gate definition for inlining at its call sites. The body is deliberately
     * not visited here: it describes a template over formal qubits, not operations on registers.
     */
    @Override
    public Void visitGateStatement(OpenQASM3Parser.GateStatementContext ctx) {
        String gateName = ctx.Identifier().getText();
        if (isBuiltInGate(gateName)) {
            throw new QasmParseException("Gate definition '%s' shadows a built-in gate.".formatted(gateName));
        }
        if (gateDefinitions.put(gateName, ctx) != null) {
            throw new QasmParseException("Gate '%s' is defined more than once.".formatted(gateName));
        }
        return null;
    }

    /**
     * Unrolls a for loop over a constant range or set by visiting the body once per iteration
     * value, with the loop variable bound in the expression evaluator. Loops whose iteration
     * values are not compile-time constants (arrays, aliases) cannot be represented as a static
     * circuit and are rejected.
     *
     * <p>When every pass turns out to have emitted the same operations on the same qubits — that is,
     * the loop counter never reached the gates — the extra copies are dropped again and a
     * {@link LoopBlock} is put over the first pass instead, so the editor can draw the body once
     * inside a frame with a repeat count. A loop whose passes differ ({@code cx q[i], q[i+1]}) stays
     * unrolled and unmarked, exactly as before: with one wire per row there is no honest way to draw
     * "×n" over gates that each sit somewhere else.
     *
     * <p>Deciding this by comparing what was emitted rather than by inspecting where the counter
     * appears keeps the rule independent of how the body is written — a counter used only in a
     * folded {@code if} condition, or in an angle that happens to come out the same, lands on the
     * right side of the line by construction.
     */
    @Override
    public Void visitForStatement(OpenQASM3Parser.ForStatementContext ctx) {
        String loopVariable = ctx.Identifier().getText();
        List<Double> values = resolveLoopValues(ctx);
        if (values.isEmpty()) {
            return null;
        }

        // Inside a gate body there are no circuit operations to frame — the gate is already drawn as
        // one box, and its contents are not laid out in the circuit's layers.
        boolean framable = definitionUnderConstruction == null && values.size() > 1;

        List<LoopCapture> passes = new ArrayList<>(framable ? values.size() : 0);
        Double previousBinding = evaluator.bind(loopVariable, values.getFirst());
        try {
            for (double value : values) {
                if (++unrolledIterations > MAX_LOOP_ITERATIONS) {
                    throw loopBudgetExceeded();
                }
                evaluator.bind(loopVariable, value);
                if (framable) {
                    passes.add(runCapturedPass(ctx));
                } else {
                    visit(ctx.body);
                }
            }
        } finally {
            evaluator.restore(loopVariable, previousBinding);
        }

        if (framable) {
            finishLoop(passes);
        }
        return null;
    }

    /** Visits the loop body once, recording everything it emits into a fresh capture frame. */
    private LoopCapture runCapturedPass(OpenQASM3Parser.ForStatementContext ctx) {
        LoopCapture pass = new LoopCapture();
        loopCaptures.push(pass);
        try {
            visit(ctx.body);
        } finally {
            loopCaptures.pop();
        }
        return pass;
    }

    /**
     * Collapses the unrolled passes into a framed body when they are all alike, and reports whatever
     * survived to the enclosing loop iteration, if there is one.
     */
    private void finishLoop(List<LoopCapture> passes) {
        LoopCapture first = passes.getFirst();
        List<LoopCapture> repetitions = passes.subList(1, passes.size());

        if (repetitions.stream().allMatch(pass -> isSamePass(first, pass)) && !first.operations().isEmpty()) {
            discard(repetitions);
            LoopBlock block = new LoopBlock(passes.size(), first.operations().stream().map(QuantumOperation::getId).toList());
            circuit.addLoopBlock(block);
            first.loopBlocks().add(block);
            reportToEnclosingIteration(first);
            return;
        }

        passes.forEach(this::reportToEnclosingIteration);
    }

    /** Two passes are alike when they emitted the same operations, in order, and the same frames. */
    private boolean isSamePass(LoopCapture a, LoopCapture b) {
        if (a.operations().size() != b.operations().size() || a.loopBlocks().size() != b.loopBlocks().size()) {
            return false;
        }
        for (int i = 0; i < a.operations().size(); i++) {
            if (!a.operations().get(i).isStructurallyEqualTo(b.operations().get(i))) {
                return false;
            }
        }
        // A nested loop that collapsed leaves a frame behind; two passes only match if their inner
        // loops repeat equally often, otherwise the outer frame would hide a real difference.
        for (int i = 0; i < a.loopBlocks().size(); i++) {
            if (a.loopBlocks().get(i).getRepeatCount() != b.loopBlocks().get(i).getRepeatCount()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Removes the redundant passes from the circuit again and refunds their share of the operation
     * budget — they never end up in the result, so charging for them would cap the repeat count of a
     * perfectly small loop body.
     */
    private void discard(List<LoopCapture> passes) {
        List<String> operationIds = passes
            .stream()
            .flatMap(pass -> pass.operations().stream())
            .map(QuantumOperation::getId)
            .toList();
        circuit.removeQuantumOperations(operationIds);
        circuit.removeLoopBlocks(
            passes
                .stream()
                .flatMap(pass -> pass.loopBlocks().stream())
                .map(LoopBlock::getId)
                .toList()
        );
        emittedOperations -= operationIds.size();
    }

    /** Hands a pass's surviving content to the loop one level out, so it can compare its own passes. */
    private void reportToEnclosingIteration(LoopCapture pass) {
        LoopCapture enclosing = loopCaptures.peek();
        if (enclosing != null) {
            enclosing.operations().addAll(pass.operations());
            enclosing.loopBlocks().addAll(pass.loopBlocks());
        }
    }

    /**
     * Folds an if statement whose condition is a compile-time constant, e.g.
     * {@code if (bool(a_in[i])) x a[i];} with a constant {@code a_in}. Conditions depending on
     * runtime values (measurement results, mutable variables) have no static circuit form.
     */
    @Override
    public Void visitIfStatement(OpenQASM3Parser.IfStatementContext ctx) {
        double condition;
        try {
            condition = evaluator.evaluate(ctx.expression());
        } catch (QasmParseException ex) {
            throw new QasmParseException(
                "'if' condition '%s' is not a compile-time constant and cannot be represented as a static circuit: %s".formatted(
                    ctx.expression().getText(),
                    ex.getMessage()
                )
            );
        }

        if (condition != 0.0) {
            visit(ctx.if_body);
        } else if (ctx.else_body != null) {
            visit(ctx.else_body);
        }
        return null;
    }

    /** Binds a `const` declaration so it can be used in loop bounds, indices, and angles. */
    @Override
    public Void visitConstDeclarationStatement(OpenQASM3Parser.ConstDeclarationStatementContext ctx) {
        String name = ctx.Identifier().getText();
        OpenQASM3Parser.ExpressionContext expression = ctx.declarationExpression().expression();
        if (expression == null) {
            throw new QasmParseException(
                "Unsupported const declaration '%s': only numeric constants are supported.".formatted(ctx.getText())
            );
        }
        evaluator.bindWithWidth(name, evaluator.evaluate(expression), bitWidthOf(ctx.scalarType()));
        return null;
    }

    /**
     * Binds classical declarations with a constant initializer (e.g. {@code uint[4] a_in = 1;}) so
     * they can drive constant folding. Everything else (no initializer, measurement results,
     * arrays) stays unbound, which turns a later use into a clear parse error instead of a
     * silently wrong value.
     */
    @Override
    public Void visitClassicalDeclarationStatement(OpenQASM3Parser.ClassicalDeclarationStatementContext ctx) {
        String name = ctx.Identifier().getText();

        // `bit[5] ans;` is the OpenQASM 3 spelling of `creg ans[5];` -- a place to measure into,
        // not a constant to fold, so it becomes a register and stays unbound for the evaluator.
        if (ctx.scalarType() != null && ctx.scalarType().BIT() != null) {
            declareClassicRegister(name, sizeOf(ctx.scalarType().designator(), "classic register size"));
            evaluator.unbind(name);
            return null;
        }

        OpenQASM3Parser.DeclarationExpressionContext declaration = ctx.declarationExpression();
        if (declaration == null || declaration.expression() == null) {
            evaluator.unbind(name);
            return null;
        }
        try {
            evaluator.bindWithWidth(name, evaluator.evaluate(declaration.expression()), bitWidthOf(ctx.scalarType()));
        } catch (QasmParseException ex) {
            evaluator.unbind(name);
        }
        return null;
    }

    /**
     * A measurement (`measure b[0] -> ans[0];`, or a slice like `measure b[0:3] -> ans[0:3];`).
     *
     * <p>The classic bit is not optional: the circuit model requires a measurement to assign its
     * result somewhere, and inventing a register the user never declared would put state into the
     * circuit that its source does not contain. A bare `measure q[0];` is therefore a clear error
     * rather than a silent half-measurement.
     */
    @Override
    public Void visitMeasureArrowAssignmentStatement(OpenQASM3Parser.MeasureArrowAssignmentStatementContext ctx) {
        if (ctx.measureExpression() == null) {
            // e.g. a `defcal` style quantum call, which has no editor representation.
            throw new QasmParseException("Unsupported measurement statement: " + ctx.getText());
        }
        if (ctx.indexedIdentifier() == null) {
            rejectMeasurementInGateBody(ctx);
            throw new QasmParseException(
                "A measurement must assign its result to a classic bit, e.g. `measure %s -> c[0];`.".formatted(
                    ctx.measureExpression().gateOperand().getText()
                )
            );
        }

        emitMeasurements(ctx, ctx.measureExpression().gateOperand(), ctx.indexedIdentifier());
        return null;
    }

    /**
     * Emits one {@link Measurement} per measured qubit, paired position by position with the classic
     * bits. Shared by `measure q -> c;` and `c = measure q;`, which mean the same. A slice or a whole
     * register expands into one measurement per bit.
     */
    private void emitMeasurements(
        ParserRuleContext ctx,
        OpenQASM3Parser.GateOperandContext measuredOperand,
        OpenQASM3Parser.IndexedIdentifierContext target
    ) {
        rejectMeasurementInGateBody(ctx);

        List<ElementSelector> targetQubits = resolveMeasuredQubits(measuredOperand);
        List<ElementSelector> classicBits = resolveClassicBits(target);
        if (targetQubits.size() != classicBits.size()) {
            throw new QasmParseException(
                "Measurement assigns %d qubit(s) to %d classic bit(s) in '%s'; both sides must be the same width.".formatted(
                    targetQubits.size(),
                    classicBits.size(),
                    ctx.getText()
                )
            );
        }

        // One operation per bit: a Measurement targets exactly one qubit by construction.
        for (int i = 0; i < targetQubits.size(); i++) {
            addOperation(
                new Measurement(
                    QuantumOperationLibrary.MEASURE,
                    false,
                    List.of(targetQubits.get(i)),
                    List.of(),
                    List.of(classicBits.get(i))
                )
            );
        }
    }

    private void rejectMeasurementInGateBody(ParserRuleContext ctx) {
        if (definitionUnderConstruction != null || qubitBindings != null) {
            throw new QasmParseException("A gate body cannot contain a measurement, but '%s' does.".formatted(ctx.getText()));
        }
    }

    /**
     * A reset (`reset cin;`, or a whole register).
     *
     * <p>A circuit starts in |0...0>, so resetting a qubit that nothing has touched yet asks for the
     * state it is already in -- the statement is redundant and emitting nothing keeps the circuit
     * exactly right. That is the shape real files use it in: a block of resets at the top saying
     * "start from zero".
     *
     * <p>A reset *after* something acted on the qubit is a different operation entirely -- it collapses
     * live state mid-circuit -- and there is no operation type for it. It is rejected rather than
     * dropped, because dropping it would leave a circuit that quietly computes something else.
     */
    @Override
    public Void visitResetStatement(OpenQASM3Parser.ResetStatementContext ctx) {
        if (definitionUnderConstruction != null || qubitBindings != null) {
            throw new QasmParseException("A gate body cannot contain a reset, but '%s' does.".formatted(ctx.getText()));
        }

        for (ElementSelector qubit : parseOperandSlots(ctx.gateOperand())) {
            if (isQubitInUse(qubit)) {
                throw new QasmParseException(
                    "Reset of a qubit that operations already act on is not supported ('%s'); only a reset before any operation, which a circuit does anyway, can be expressed.".formatted(
                        ctx.getText()
                    )
                );
            }
        }
        return null;
    }

    /** Whether any operation already placed in the circuit acts on the given qubit. */
    private boolean isQubitInUse(ElementSelector qubit) {
        for (Layer layer : circuit.getLayers()) {
            for (QuantumOperation operation : layer.getQuantumOperations()) {
                // The bound qubits, not getUsedQubits(): a composite gate holds every qubit it was
                // called on, and a wire it merely covers is still no longer untouched.
                if (operation.getTargetQubits().contains(qubit) || operation.getControlQubits().contains(qubit)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * An assigned variable is no longer a compile-time constant, so its binding is dropped.
     *
     * <p>`c = measure q;` is the other spelling of `measure q -> c;` and emits the same measurements.
     */
    @Override
    public Void visitAssignmentStatement(OpenQASM3Parser.AssignmentStatementContext ctx) {
        if (ctx.measureExpression() != null) {
            if (ctx.EQUALS() == null) {
                throw new QasmParseException(
                    "A measurement can only be assigned with '=', not combined with '%s' in '%s'.".formatted(
                        ctx.op.getText(),
                        ctx.getText()
                    )
                );
            }
            emitMeasurements(ctx, ctx.measureExpression().gateOperand(), ctx.indexedIdentifier());
        }
        evaluator.unbind(ctx.indexedIdentifier().Identifier().getText());
        return null;
    }

    // Runtime control flow has no static circuit representation. Rejecting it explicitly beats
    // the default visitor behavior, which would silently descend into the body and add its gates
    // unconditionally.

    @Override
    public Void visitWhileStatement(OpenQASM3Parser.WhileStatementContext ctx) {
        throw new QasmParseException("'while' loops depend on runtime values and cannot be represented as a static circuit.");
    }

    @Override
    public Void visitSwitchStatement(OpenQASM3Parser.SwitchStatementContext ctx) {
        throw new QasmParseException("'switch' statements are not supported yet.");
    }

    @Override
    public Void visitBreakStatement(OpenQASM3Parser.BreakStatementContext ctx) {
        throw new QasmParseException("'break' is not supported: loops must have a constant iteration count.");
    }

    @Override
    public Void visitContinueStatement(OpenQASM3Parser.ContinueStatementContext ctx) {
        throw new QasmParseException("'continue' is not supported: loops must have a constant iteration count.");
    }

    @Override
    public Void visitDefStatement(OpenQASM3Parser.DefStatementContext ctx) {
        throw new QasmParseException("Subroutine definitions ('def') are not supported yet.");
    }

    /**
     * Returns the {@link GateDefinition} for a call, building it on first use.
     *
     * <p>The cache key includes the arguments because a parametrized gate's body depends on them:
     * {@code myrot(pi)} and {@code myrot(pi/2)} are different bodies and therefore different
     * definitions, while repeated identical calls share one — so {@code bell q[0], q[1]} and
     * {@code bell q[2], q[3]} refer to the same definition, as a reader would expect.
     */
    private GateDefinition resolveDefinition(String gateName, OpenQASM3Parser.GateStatementContext definition, List<Double> arguments) {
        String cacheKey = gateName + arguments;
        GateDefinition cached = definitionCache.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        GateDefinition built = buildDefinition(gateName, definition, arguments);
        definitionCache.put(cacheKey, built);
        return built;
    }

    /**
     * Builds a gate definition by visiting its body with the formal qubits bound to the definition's
     * own formal selectors — rather than to a call site's qubits, which is what the previous inlining
     * did. Emitted operations are redirected into the definition's body via
     * {@link #definitionUnderConstruction}, so a nested gate call becomes a nested composite instead
     * of being flattened.
     */
    private GateDefinition buildDefinition(String gateName, OpenQASM3Parser.GateStatementContext definition, List<Double> arguments) {
        if (gateCallStack.contains(gateName)) {
            List<String> chain = new ArrayList<>(gateCallStack);
            chain.add(gateName);
            throw new QasmParseException("Recursive gate definition: %s.".formatted(String.join(" -> ", chain)));
        }

        List<String> formalParameters = definition.params == null ? List.of() : identifiers(definition.params);
        if (formalParameters.size() != arguments.size()) {
            throw new QasmParseException(
                "Gate '%s' expects %d parameter(s) but got %d.".formatted(gateName, formalParameters.size(), arguments.size())
            );
        }

        GateDefinition gate = new GateDefinition(gateName, identifiers(definition.qubits));

        Map<String, ElementSelector> bindings = new HashMap<>();
        List<String> formalQubits = gate.getParameterNames();
        for (int i = 0; i < formalQubits.size(); i++) {
            bindings.put(formalQubits.get(i), gate.selectorFor(i));
        }

        Map<String, Double> previousParameters = new HashMap<>();
        for (int i = 0; i < formalParameters.size(); i++) {
            previousParameters.put(formalParameters.get(i), evaluator.bind(formalParameters.get(i), arguments.get(i)));
        }

        Map<String, ElementSelector> previousQubitBindings = qubitBindings;
        GateDefinition previousDefinition = definitionUnderConstruction;
        qubitBindings = bindings;
        definitionUnderConstruction = gate;
        gateCallStack.add(gateName);
        try {
            visit(definition.scope());
        } finally {
            gateCallStack.removeLast();
            definitionUnderConstruction = previousDefinition;
            qubitBindings = previousQubitBindings;
            previousParameters.forEach(evaluator::restore);
        }
        return gate;
    }

    /** Resolves the iteration values of a for loop: a constant range `[start:(step:)?stop]` or a set `{a, b, c}`. */
    private List<Double> resolveLoopValues(OpenQASM3Parser.ForStatementContext ctx) {
        if (ctx.setExpression() != null) {
            List<Double> values = new ArrayList<>();
            for (OpenQASM3Parser.ExpressionContext expression : ctx.setExpression().expression()) {
                values.add(evaluator.evaluate(expression));
            }
            return values;
        }
        if (ctx.rangeExpression() != null) {
            return resolveRangeValues(ctx.rangeExpression());
        }
        // Third grammar alternative: iteration over an array or register alias (runtime values).
        throw new QasmParseException(
            "Unsupported for-loop source '%s': only constant ranges like [0:3] or sets like {0, 2, 4} can be unrolled.".formatted(
                ctx.expression().getText()
            )
        );
    }

    private List<Double> resolveRangeValues(OpenQASM3Parser.RangeExpressionContext range) {
        // The range grammar rule is shared with register slicing, where open ends like [0:] are
        // legal — in for loops both endpoints are mandatory, so validate the shape by counts.
        List<OpenQASM3Parser.ExpressionContext> expressions = range.expression();
        int colons = range.COLON().size();

        long start;
        long step;
        long stop;
        if (colons == 1 && expressions.size() == 2) {
            start = evaluator.evaluateInt(expressions.get(0), "loop range start");
            step = 1;
            stop = evaluator.evaluateInt(expressions.get(1), "loop range stop");
        } else if (colons == 2 && expressions.size() == 3) {
            start = evaluator.evaluateInt(expressions.get(0), "loop range start");
            step = evaluator.evaluateInt(expressions.get(1), "loop range step");
            stop = evaluator.evaluateInt(expressions.get(2), "loop range stop");
        } else {
            throw new QasmParseException(
                "For-loop range '[%s]' must specify both start and stop, e.g. [0:3] or [0:2:8].".formatted(range.getText())
            );
        }

        if (step == 0) {
            throw new QasmParseException("For-loop range '[%s]' has step 0 and would never terminate.".formatted(range.getText()));
        }

        // The stop value is inclusive in OpenQASM 3; a range whose step points away from stop is empty.
        long count = 0;
        if ((step > 0 && start <= stop) || (step < 0 && start >= stop)) {
            count = (stop - start) / step + 1;
        }
        if (count > MAX_LOOP_ITERATIONS) {
            throw loopBudgetExceeded();
        }

        List<Double> values = new ArrayList<>();
        for (long i = 0; i < count; i++) {
            values.add((double) (start + i * step));
        }
        return values;
    }

    private QasmParseException loopBudgetExceeded() {
        return new QasmParseException("Loop unrolling exceeded the limit of %d total iterations.".formatted(MAX_LOOP_ITERATIONS));
    }

    /**
     * Emits an operation into whatever is currently being built: the body of a gate definition while
     * one is under construction, the circuit itself otherwise.
     */
    private void addOperation(QuantumOperation operation) {
        if (++emittedOperations > MAX_OPERATIONS) {
            throw new QasmParseException("Expanding loops and gate calls exceeded the limit of %d operations.".formatted(MAX_OPERATIONS));
        }
        if (definitionUnderConstruction != null) {
            definitionUnderConstruction.addOperation(operation);
        } else {
            circuit.addQuantumOperation(operation, circuit.getLayers().size());
            if (!loopCaptures.isEmpty()) {
                loopCaptures.peek().operations().add(operation);
            }
        }
    }

    /**
     * The qubits one gate operand stands for: one for {@code q[0]} or a formal gate qubit, the whole
     * register for a bare {@code q}, and the selected ones for a slice like {@code q[0:1]}.
     */
    private List<ElementSelector> parseOperandSlots(OpenQASM3Parser.GateOperandContext operand) {
        // Inside a gate body only the formal qubits are visible, and each of them is exactly one
        // qubit -- there is no register there to broadcast over.
        if (qubitBindings != null) {
            return List.of(parseOperand(operand));
        }

        var indexedIdentifier = operand.indexedIdentifier();
        if (indexedIdentifier == null) {
            // e.g. a hardware qubit like `$0`, which the editor model does not represent.
            throw new QasmParseException("Unsupported gate operand: " + operand.getText());
        }

        String name = indexedIdentifier.Identifier().getText();
        Register register = circuit
            .getRegisterByName(name)
            .orElseThrow(() -> new QasmParseException("Gate references unknown qubit register '" + name + "'."));
        if (!(register instanceof QuantumRegister quantumRegister)) {
            throw new QasmParseException("Gate references '%s', which is a classic register and cannot hold a qubit.".formatted(name));
        }

        return resolveSelectors(indexedIdentifier, quantumRegister.getId(), quantumRegister.getNumberOfQubits(), name, "qubit");
    }

    /** Resolves a single gate operand (e.g. {@code q[0]}, {@code q[i + 1]} or a formal gate qubit). */
    private ElementSelector parseOperand(OpenQASM3Parser.GateOperandContext operand) {
        var indexedIdentifier = operand.indexedIdentifier();
        if (indexedIdentifier == null) {
            // e.g. a hardware qubit like `$0`, which the editor model does not represent.
            throw new QasmParseException("Unsupported gate operand: " + operand.getText());
        }

        String name = indexedIdentifier.Identifier().getText();
        List<OpenQASM3Parser.IndexOperatorContext> indices = indexedIdentifier.indexOperator();

        if (qubitBindings != null) {
            // A gate body may only use its own formal qubits, so they shadow same-named registers.
            ElementSelector bound = qubitBindings.get(name);
            if (bound == null) {
                throw new QasmParseException(
                    "Gate body may only use its formal qubit parameters, but '%s' is not one of them.".formatted(name)
                );
            }
            if (indices != null && !indices.isEmpty()) {
                throw new QasmParseException("Formal gate qubit '%s' cannot be indexed.".formatted(name));
            }
            // A fresh selector per operation: selectors are mutable and must not be shared.
            return new ElementSelector(bound.getRegisterId(), bound.getIndex());
        }

        // Classical registers live in the circuit too now, so a name alone no longer proves this is
        // a qubit: `x ans[0];` on a creg would otherwise select into it and corrupt the circuit.
        Register register = circuit
            .getRegisterByName(name)
            .orElseThrow(() -> new QasmParseException("Gate references unknown qubit register '" + name + "'."));
        if (!(register instanceof QuantumRegister)) {
            throw new QasmParseException("Gate references '%s', which is a classic register and cannot hold a qubit.".formatted(name));
        }
        String registerId = register.getId();

        int index = 0;
        if (indices != null && !indices.isEmpty()) {
            List<OpenQASM3Parser.ExpressionContext> exprs = indices.getFirst().expression();
            if (exprs != null && !exprs.isEmpty()) {
                index = toIntExact(evaluator.evaluateInt(exprs.getFirst(), "qubit index"));
            }
        }
        return new ElementSelector(registerId, index);
    }

    /** The qubits a measurement reads, expanding a slice like {@code b[0:3]}. */
    private List<ElementSelector> resolveMeasuredQubits(OpenQASM3Parser.GateOperandContext operand) {
        var indexedIdentifier = operand.indexedIdentifier();
        if (indexedIdentifier == null) {
            throw new QasmParseException("Unsupported measurement operand: " + operand.getText());
        }

        String name = indexedIdentifier.Identifier().getText();
        QuantumRegister register = circuit
            .getRegisterByName(name)
            .filter(QuantumRegister.class::isInstance)
            .map(QuantumRegister.class::cast)
            .orElseThrow(() -> new QasmParseException("Measurement reads unknown qubit register '" + name + "'."));

        return resolveSelectors(indexedIdentifier, register.getId(), register.getNumberOfQubits(), name, "qubit");
    }

    /** The classic bits a measurement writes to, expanding a slice like {@code ans[0:3]}. */
    private List<ElementSelector> resolveClassicBits(OpenQASM3Parser.IndexedIdentifierContext indexedIdentifier) {
        String name = indexedIdentifier.Identifier().getText();
        ClassicRegister register = circuit
            .getRegisterByName(name)
            .flatMap(Register::asClassic)
            .orElseThrow(() -> new QasmParseException("Measurement writes to unknown classic register '" + name + "'."));

        return resolveSelectors(indexedIdentifier, register.getId(), register.getNumberOfBits(), name, "classic bit");
    }

    /**
     * Indices an {@code indexedIdentifier} selects in a register of the given size: the whole
     * register when unindexed, one index for {@code r[i]}, and the expanded slice for {@code r[a:b]}.
     *
     * <p>Shared by measurements and gate operands, which select the same way.
     */
    private List<ElementSelector> resolveSelectors(
        OpenQASM3Parser.IndexedIdentifierContext indexedIdentifier,
        String registerId,
        int registerSize,
        String registerName,
        String what
    ) {
        List<ElementSelector> selectors = new ArrayList<>();
        for (int index : selectedIndices(indexedIdentifier, registerSize, what)) {
            if (index < 0 || index >= registerSize) {
                throw new QasmParseException(
                    "%s index %d is outside register '%s', which has %d.".formatted(what, index, registerName, registerSize)
                );
            }
            selectors.add(new ElementSelector(registerId, index));
        }
        if (selectors.isEmpty()) {
            throw new QasmParseException("Selection covers no %s in register '%s'.".formatted(what, registerName));
        }
        return selectors;
    }

    /** Every index for an unindexed register, the listed ones for `r[i]`, the expanded slice for `r[a:b]`. */
    private List<Integer> selectedIndices(OpenQASM3Parser.IndexedIdentifierContext indexedIdentifier, int registerSize, String what) {
        List<OpenQASM3Parser.IndexOperatorContext> indexOperators = indexedIdentifier.indexOperator();
        if (indexOperators == null || indexOperators.isEmpty()) {
            // `measure b -> ans;` addresses the whole register.
            List<Integer> indices = new ArrayList<>();
            for (int i = 0; i < registerSize; i++) {
                indices.add(i);
            }
            return indices;
        }

        OpenQASM3Parser.IndexOperatorContext indexOperator = indexOperators.getFirst();
        if (indexOperator.rangeExpression() != null && !indexOperator.rangeExpression().isEmpty()) {
            return sliceIndices(indexOperator.rangeExpression().getFirst(), registerSize, what);
        }
        List<Integer> indices = new ArrayList<>();
        for (OpenQASM3Parser.ExpressionContext expression : indexOperator.expression()) {
            indices.add(toIntExact(evaluator.evaluateInt(expression, what + " index")));
        }
        return indices;
    }

    /**
     * Expands a register slice. Unlike a for-loop range both endpoints are optional here -- `[0:]`
     * and `[:3]` are legal register slices -- so they default to the register's own bounds. The
     * stop is inclusive, matching the loop ranges.
     */
    private List<Integer> sliceIndices(OpenQASM3Parser.RangeExpressionContext range, int registerSize, String what) {
        SliceBounds bounds = sliceBounds(range, registerSize, what);
        long step = bounds.step();
        if (step == 0) {
            throw new QasmParseException("A %s slice step cannot be zero in '[%s]'.".formatted(what, range.getText()));
        }

        List<Integer> indices = new ArrayList<>();
        for (long value = bounds.start(); step > 0 ? value <= bounds.stop() : value >= bounds.stop(); value += step) {
            indices.add(toIntExact(value));
            if (indices.size() > registerSize) {
                throw new QasmParseException("Slice '[%s]' selects more than register size %d.".formatted(range.getText(), registerSize));
            }
        }
        return indices;
    }

    private record SliceBounds(long start, long step, long stop) {}

    /** Start, step and stop of a slice, an open end standing for the register's own bound. */
    private SliceBounds sliceBounds(OpenQASM3Parser.RangeExpressionContext range, int registerSize, String what) {
        List<OpenQASM3Parser.ExpressionContext> expressions = range.expression();
        int colons = range.COLON().size();

        if (colons == 2 && expressions.size() == 3) {
            long start = evaluator.evaluateInt(expressions.get(0), what + SLICE_START);
            long step = evaluator.evaluateInt(expressions.get(1), what + " slice step");
            return new SliceBounds(start, step, evaluator.evaluateInt(expressions.get(2), what + SLICE_STOP));
        }
        if (colons != 1) {
            throw new QasmParseException("Unsupported %s slice '[%s]'.".formatted(what, range.getText()));
        }
        if (expressions.size() == 2) {
            long start = evaluator.evaluateInt(expressions.get(0), what + SLICE_START);
            return new SliceBounds(start, 1, evaluator.evaluateInt(expressions.get(1), what + SLICE_STOP));
        }
        if (expressions.size() == 1) {
            // One endpoint given: `[2:]` counts up from it, `[:2]` counts up to it.
            OpenQASM3Parser.ExpressionContext endpoint = expressions.getFirst();
            return range.getChild(0) == endpoint
                ? new SliceBounds(evaluator.evaluateInt(endpoint, what + SLICE_START), 1, registerSize - 1L)
                : new SliceBounds(0, 1, evaluator.evaluateInt(endpoint, what + SLICE_STOP));
        }
        return new SliceBounds(0, 1, registerSize - 1L);
    }

    private List<String> identifiers(OpenQASM3Parser.IdentifierListContext list) {
        return list.Identifier().stream().map(TerminalNode::getText).toList();
    }

    private boolean isBuiltInGate(String gateName) {
        for (QuantumOperationLibrary operation : QuantumOperationLibrary.values()) {
            if (operation.name().equalsIgnoreCase(gateName)) {
                return true;
            }
        }
        return false;
    }

    private QuantumOperationLibrary resolveGate(String gateName) {
        if (!isBuiltInGate(gateName)) {
            throw new QasmParseException("Unsupported gate '" + gateName + "'.");
        }
        return QuantumOperationLibrary.valueOf(gateName.toUpperCase(Locale.ROOT));
    }

    /** Declared bit width of a scalar type (the 4 in `uint[4]`), or null when not a constant designator. */
    private Integer bitWidthOf(OpenQASM3Parser.ScalarTypeContext type) {
        if (type == null || type.designator() == null) {
            return null;
        }
        try {
            return Math.toIntExact(evaluator.evaluateInt(type.designator().expression(), "bit width"));
        } catch (QasmParseException | ArithmeticException ex) {
            return null;
        }
    }

    private int toIntExact(long value) {
        try {
            return Math.toIntExact(value);
        } catch (ArithmeticException ex) {
            throw new QasmParseException("Value %d is out of range.".formatted(value));
        }
    }
}
