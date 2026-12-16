package edu.kit.quak.core.circuit.service;

import edu.kit.quak.core.circuit.model.QuantumCircuit;
import edu.kit.quak.core.circuit.model.layer.Layer;
import edu.kit.quak.core.circuit.model.layer.operation.CompositeQuantumGate;
import edu.kit.quak.core.circuit.model.layer.operation.ElementSelector;
import edu.kit.quak.core.circuit.model.layer.operation.ElementaryQuantumGate;
import edu.kit.quak.core.circuit.model.layer.operation.Measurement;
import edu.kit.quak.core.circuit.model.layer.operation.QuantumOperation;
import edu.kit.quak.core.circuit.model.layer.operation.SubcircuitOperation;
import edu.kit.quak.core.circuit.model.register.QuantumRegister;
import edu.kit.quak.core.circuit.model.register.Register;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Binds the contents of a referenced circuit onto the qubits a subcircuit call passes it.
 *
 * <p>A subcircuit stores only the id of the circuit it calls, so on its own it says nothing about
 * what it does. Everything that has to look inside -- simulating it, writing it out, drawing its
 * body -- needs that content expressed in the caller's qubits, which is what this produces.
 *
 * <p>The mapping is positional or explicitly indexed over the referenced circuit's qubits:
 * subcircuit qubit {@code subcircuitQubitIndices[i]} becomes the <em>i</em>-th qubit of the call.
 * Operations acting solely on imported qubits are rebound; operations acting solely on unimported
 * independent qubits are skipped; operations that link an imported qubit with an unimported qubit
 * produce a binding error explaining the missing dependency.
 */
public final class SubcircuitBinding {

    public record BindingResult(List<QuantumOperation> operations, String errorMessage) {
        public boolean isSuccess() {
            return errorMessage == null;
        }
    }

    private SubcircuitBinding() {}

    /**
     * The referenced circuit's operations in the caller's qubits, or empty when the call cannot be
     * expressed that way.
     */
    public static List<QuantumOperation> bind(QuantumCircuit definition, List<ElementSelector> callQubits) {
        return bind(definition, callQubits, null);
    }

    public static List<QuantumOperation> bind(
        QuantumCircuit definition,
        List<ElementSelector> callQubits,
        List<Integer> subcircuitQubitIndices
    ) {
        BindingResult result = bindWithResult(definition, callQubits, subcircuitQubitIndices);
        return result.isSuccess() ? result.operations() : List.of();
    }

    public static BindingResult bindWithResult(
        QuantumCircuit definition,
        List<ElementSelector> callQubits,
        List<Integer> subcircuitQubitIndices
    ) {
        if (callQubits == null || callQubits.isEmpty()) {
            return new BindingResult(List.of(), null);
        }

        DefinitionQubits defQubits = DefinitionQubits.of(definition);
        List<Integer> indices = resolveIndices(subcircuitQubitIndices, callQubits.size(), defQubits.selectors().size());
        if (indices.size() > callQubits.size()) {
            return new BindingResult(null, "Number of specified subcircuit qubit indices exceeds call qubits count.");
        }

        QubitMapping mapping = mapQubits(indices, defQubits, callQubits);
        if (mapping.errorMessage() != null) {
            return new BindingResult(null, mapping.errorMessage());
        }

        List<QuantumOperation> bound = new ArrayList<>();
        for (Layer layer : definition.getLayers()) {
            for (QuantumOperation operation : layer.getQuantumOperations()) {
                BindingResult result = bindOperation(operation, mapping.byKey(), defQubits);
                if (!result.isSuccess()) {
                    return result;
                }
                bound.addAll(result.operations());
            }
        }

        return new BindingResult(bound, null);
    }

    /** The quantum qubits of the referenced circuit in flat order, with their index and label by key. */
    private record DefinitionQubits(List<ElementSelector> selectors, Map<String, Integer> indexByKey, Map<String, String> labelByKey) {
        static DefinitionQubits of(QuantumCircuit definition) {
            List<ElementSelector> selectors = new ArrayList<>();
            Map<String, Integer> indexByKey = new HashMap<>();
            Map<String, String> labelByKey = new HashMap<>();
            for (Register register : definition.getRegisters()) {
                if (!(register instanceof QuantumRegister qr)) {
                    continue;
                }
                for (int i = 0; i < qr.getNumberOfQubits(); i++) {
                    String k = key(qr.getId(), i);
                    indexByKey.put(k, selectors.size());
                    labelByKey.put(k, qr.getName() + "[" + i + "]");
                    selectors.add(new ElementSelector(qr.getId(), i));
                }
            }
            return new DefinitionQubits(selectors, indexByKey, labelByKey);
        }

        String label(String key) {
            return labelByKey.getOrDefault(key, "q" + indexByKey.get(key));
        }
    }

    /** Definition qubit key to call qubit, or the reason the indices cannot be mapped. */
    private record QubitMapping(Map<String, ElementSelector> byKey, String errorMessage) {}

    /** The given indices, or positional ones covering as many qubits as both sides have. */
    private static List<Integer> resolveIndices(List<Integer> subcircuitQubitIndices, int callQubitCount, int defQubitCount) {
        if (subcircuitQubitIndices != null && !subcircuitQubitIndices.isEmpty()) {
            return subcircuitQubitIndices;
        }
        List<Integer> indices = new ArrayList<>();
        int count = Math.min(callQubitCount, defQubitCount);
        for (int i = 0; i < count; i++) {
            indices.add(i);
        }
        return indices;
    }

    private static QubitMapping mapQubits(List<Integer> indices, DefinitionQubits defQubits, List<ElementSelector> callQubits) {
        Map<String, ElementSelector> mapping = new HashMap<>();
        Set<Integer> seenIndices = new HashSet<>();
        for (int pos = 0; pos < indices.size(); pos++) {
            int targetDefIndex = indices.get(pos);
            if (targetDefIndex < 0 || targetDefIndex >= defQubits.selectors().size()) {
                return new QubitMapping(null, "Subcircuit qubit index " + targetDefIndex + " is out of range for definition.");
            }
            if (!seenIndices.add(targetDefIndex)) {
                return new QubitMapping(null, "Duplicate subcircuit qubit index " + targetDefIndex + " specified.");
            }
            ElementSelector defSel = defQubits.selectors().get(targetDefIndex);
            mapping.put(key(defSel.getRegisterId(), defSel.getIndex()), callQubits.get(pos));
        }
        return new QubitMapping(mapping, null);
    }

    /**
     * One operation of the definition in the caller's qubits: nothing when it only touches unimported
     * wires, an error when it links an imported wire to an unimported one or cannot be rebound.
     */
    private static BindingResult bindOperation(
        QuantumOperation operation,
        Map<String, ElementSelector> mapping,
        DefinitionQubits defQubits
    ) {
        List<ElementSelector> involved = new ArrayList<>(operation.getTargetQubits());
        if (operation.getControlQubits() != null) {
            involved.addAll(operation.getControlQubits());
        }

        int importedCount = 0;
        String firstImportedLabel = null;
        String firstUnimportedLabel = null;
        for (ElementSelector sel : involved) {
            String k = key(sel.getRegisterId(), sel.getIndex());
            if (mapping.containsKey(k)) {
                importedCount++;
                if (firstImportedLabel == null) {
                    firstImportedLabel = defQubits.label(k);
                }
            } else if (firstUnimportedLabel == null) {
                firstUnimportedLabel = defQubits.label(k);
            }
        }

        if (importedCount == 0) {
            // Entirely on unimported wires: independent, safe to skip
            return new BindingResult(List.of(), null);
        }
        if (importedCount < involved.size()) {
            // Cross-wire operation: imported qubit is entangled/linked with unimported qubit!
            return new BindingResult(
                null,
                String.format(
                    "Subcircuit qubit %s is linked to unmapped qubit %s via %s.",
                    firstImportedLabel,
                    firstUnimportedLabel,
                    describeOperation(operation)
                )
            );
        }
        if (operation instanceof Measurement) {
            return new BindingResult(null, "Measurements on imported qubits are not supported in subcircuits.");
        }

        return rebind(operation, mapping)
            .map(rebound -> new BindingResult(List.of(rebound), null))
            .orElseGet(() -> new BindingResult(null, "Failed to rebind operation " + describeOperation(operation) + "."));
    }

    private static Optional<QuantumOperation> rebind(QuantumOperation operation, Map<String, ElementSelector> mapping) {
        List<ElementSelector> targets = new ArrayList<>();
        for (ElementSelector selector : operation.getTargetQubits()) {
            ElementSelector mapped = mapping.get(key(selector.getRegisterId(), selector.getIndex()));
            if (mapped == null) {
                return Optional.empty();
            }
            targets.add(new ElementSelector(mapped.getRegisterId(), mapped.getIndex()));
        }

        List<ElementSelector> controls = new ArrayList<>();
        for (ElementSelector selector : operation.getControlQubits() == null ? List.<ElementSelector>of() : operation.getControlQubits()) {
            ElementSelector mapped = mapping.get(key(selector.getRegisterId(), selector.getIndex()));
            if (mapped == null) {
                return Optional.empty();
            }
            controls.add(new ElementSelector(mapped.getRegisterId(), mapped.getIndex()));
        }

        // copyForQubits is the per-subclass hook, so a composite in the body stays a composite and a
        // nested subcircuit keeps pointing at its own definition.
        return Optional.of(operation.copyForQubits(targets, controls));
    }

    private static String describeOperation(QuantumOperation operation) {
        if (operation instanceof ElementaryQuantumGate elem) {
            return elem.getOperationDefinition().name();
        }
        if (operation instanceof CompositeQuantumGate comp) {
            return comp.getDefinition().getName();
        }
        if (operation instanceof SubcircuitOperation sub) {
            return sub.getDefinitionName() != null ? sub.getDefinitionName() : "subcircuit";
        }
        if (operation instanceof Measurement) {
            return "Measurement";
        }
        return operation.getClass().getSimpleName();
    }

    private static String key(String registerId, int index) {
        return registerId + "#" + index;
    }
}
