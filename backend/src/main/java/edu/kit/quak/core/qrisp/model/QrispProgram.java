package edu.kit.quak.core.qrisp.model;

import java.util.List;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;
import lombok.NonNull;

/**
 * Models the whole Qrisp program, represented by the program file in the project.
 *
 * <p>The program is one ordered list of statements and it runs top to bottom.
 * Statements refer to each other by id.
 * A name that is assigned again later (e.g. a second {@code a = QuantumVariable(3)})
 * is a new statement with a new id.
 * The validator checks that the statements are consistent (e.g. no duplicate names, no use of a variable before it is declared).
 *
 * <p>Note: The statement list is copied when the program is built and cannot be changed afterwards
 * -> A save replaces the whole program
 */
@Getter
public class QrispProgram {

    private final String id;
    private final String projectId;
    private final String fileId;

    /** The implicit session all variables live in **/
    /** Multiple sessions may be added in the future */
    private final QuantumSession session;

    private final List<Statement> statements;

    public QrispProgram(String projectId, String fileId) {
        this(UUID.randomUUID().toString(), projectId, fileId, new QuantumSession(UUID.randomUUID().toString()), List.of());
    }

    /** Rebuilds a program from a save */
    @Builder
    public QrispProgram(@NonNull String id, String projectId, String fileId, @NonNull QuantumSession session, List<Statement> statements) {
        this.id = id;
        this.projectId = projectId;
        this.fileId = fileId;
        this.session = session;
        // copyOf is used to make sure the list is unmodifiable and cannot be changed from outside the class
        this.statements = statements == null ? List.of() : List.copyOf(statements);
    }
}
