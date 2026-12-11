package edu.kit.quak.infrastructure.filesystem.in.web.rest.dto;

import jakarta.validation.constraints.NotNull;
import java.util.Arrays;

public record FileContentRequest(@NotNull byte[] content) {
    @Override
    public boolean equals(Object o) {
        return o instanceof FileContentRequest(byte[] otherContent) && Arrays.equals(content, otherContent);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(content);
    }

    @Override
    public String toString() {
        return "FileContentRequest[content=" + Arrays.toString(content) + "]";
    }
}
