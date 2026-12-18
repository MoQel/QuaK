package edu.kit.quak.infrastructure.user.in.web.rest.dto;

import edu.kit.quak.core.user.model.ProjectRole;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/**
 * Request DTO for assigning a role to a user on a project.
 *
 * @param userId the UUID of the user to assign the role to
 * @param role   the role to assign
 */
public record ProjectRoleRequest(
    @NotNull(message = "User ID is required") UUID userId,
    @NotNull(message = "Role is required") ProjectRole role
) {}
