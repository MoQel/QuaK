package edu.kit.quak.infrastructure.circuit.in.web.rest.mapper;

import static org.junit.jupiter.api.Assertions.*;

import edu.kit.quak.core.circuit.exceptions.InvalidOperationConfigurationException;
import edu.kit.quak.core.circuit.model.layer.operation.ElementSelector;
import edu.kit.quak.core.circuit.model.layer.operation.ElementaryQuantumGate;
import edu.kit.quak.core.circuit.model.layer.operation.Measurement;
import edu.kit.quak.core.circuit.model.layer.operation.QuantumOperation;
import edu.kit.quak.core.circuit.model.layer.operation.SubcircuitOperation;
import edu.kit.quak.core.circuit.model.layer.operation.library.QuantumOperationLibrary;
import edu.kit.quak.infrastructure.circuit.in.web.rest.dto.ElementSelectorDto;
import edu.kit.quak.infrastructure.circuit.in.web.rest.dto.ElementaryQuantumGateDto;
import edu.kit.quak.infrastructure.circuit.in.web.rest.dto.MeasurementDto;
import edu.kit.quak.infrastructure.circuit.in.web.rest.dto.QuantumOperationDto;
import edu.kit.quak.infrastructure.circuit.in.web.rest.dto.SubcircuitOperationDto;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuantumOperationDtoMapperTest {

    @Spy
    private ElementSelectorDtoMapperImpl qubitSelectorDtoMapper;

    @InjectMocks
    private QuantumOperationDtoMapperImpl mapper;

    @Test
    void toResponse() {
        // Arrange
        ElementSelector target = new ElementSelector("reg_id", 0);
        ElementSelector classicBit = new ElementSelector("reg_id", 1);

        ElementaryQuantumGate gate = new ElementaryQuantumGate(QuantumOperationLibrary.X, false, List.of(target), null, 0d);
        Measurement measurement = new Measurement(QuantumOperationLibrary.MEASURE, false, List.of(target), null, List.of(classicBit));
        SubcircuitOperation composite = new SubcircuitOperation(false, List.of(target), null, "target-circuit-123");

        // Act
        QuantumOperationDto gateResponse = mapper.toResponse(gate);
        QuantumOperationDto measurementResponse = mapper.toResponse(measurement);
        QuantumOperationDto compositeResponse = mapper.toResponse(composite);

        // Assert
        assertNotNull(gateResponse);
        assertEquals(gate.getId(), gateResponse.getId());
        assertEquals(QuantumOperationLibrary.X.name(), gateResponse.getIdentifier());

        assertNotNull(measurementResponse);
        assertEquals(measurement.getId(), measurementResponse.getId());
        assertEquals(QuantumOperationLibrary.MEASURE.name(), measurementResponse.getIdentifier());

        assertNotNull(compositeResponse);
        assertInstanceOf(SubcircuitOperationDto.class, compositeResponse);
        SubcircuitOperationDto compositeDto = (SubcircuitOperationDto) compositeResponse;
        assertEquals(composite.getId(), compositeDto.getId());
        assertEquals("target-circuit-123", compositeDto.getDefinitionCircuitId());
    }

    @Test
    void toDomain() {
        // Arrange
        ElementSelectorDto target = new ElementSelectorDto("reg_id", 0);
        ElementSelectorDto classicBit = new ElementSelectorDto("reg_id", 1);

        ElementaryQuantumGateDto gateDto = new ElementaryQuantumGateDto(
            "id",
            QuantumOperationLibrary.X.name(),
            false,
            List.of(target),
            null,
            0d
        );
        MeasurementDto measurementDto = new MeasurementDto(
            "id",
            QuantumOperationLibrary.MEASURE.name(),
            false,
            List.of(target),
            null,
            List.of(classicBit)
        );
        SubcircuitOperationDto compositeDto = new SubcircuitOperationDto("id", null, false, List.of(target), null, "target-circuit-123");

        // Act
        QuantumOperation gate = mapper.toDomain(gateDto);
        QuantumOperation measurement = mapper.toDomain(measurementDto);
        QuantumOperation composite = mapper.toDomain(compositeDto);

        // Assert
        assertNotNull(gate);
        assertInstanceOf(ElementaryQuantumGate.class, gate);
        assertEquals(gateDto.getId(), gate.getId()); // Provided ids are kept (stable identity across saves)
        assertEquals(QuantumOperationLibrary.X, ((ElementaryQuantumGate) gate).getOperationDefinition());

        assertNotNull(measurement);
        assertInstanceOf(Measurement.class, measurement);
        assertEquals(measurementDto.getId(), measurement.getId());
        assertEquals(QuantumOperationLibrary.MEASURE, ((Measurement) measurement).getOperationDefinition());

        assertNotNull(composite);
        assertInstanceOf(SubcircuitOperation.class, composite);
        assertEquals(compositeDto.getId(), composite.getId());
        assertEquals("target-circuit-123", ((SubcircuitOperation) composite).getDefinitionCircuitId());
    }

    @Test
    void toDomain_rejectsControlledMeasurement() {
        // Arrange
        ElementSelectorDto target = new ElementSelectorDto("reg_id", 0);
        ElementSelectorDto control = new ElementSelectorDto("reg_id", 1);
        ElementSelectorDto classicBit = new ElementSelectorDto("creg_id", 0);

        // Act & Assert
        String name = QuantumOperationLibrary.MEASURE.name();
        List<ElementSelectorDto> targets = List.of(target);
        List<ElementSelectorDto> controls = List.of(control);
        List<ElementSelectorDto> classicBits = List.of(classicBit);
        assertThrows(InvalidOperationConfigurationException.class, () ->
            new MeasurementDto("id", name, false, targets, controls, classicBits)
        );
    }

    @Test
    void toDomain_withoutId_generatesOne() {
        // Arrange
        ElementSelectorDto target = new ElementSelectorDto("reg_id", 0);
        ElementaryQuantumGateDto gateDto = new ElementaryQuantumGateDto(
            null,
            QuantumOperationLibrary.X.name(),
            false,
            List.of(target),
            null,
            0d
        );

        // Act
        QuantumOperation gate = mapper.toDomain(gateDto);

        // Assert: missing ids fall back to a freshly generated one
        assertNotNull(gate.getId());
    }
}
