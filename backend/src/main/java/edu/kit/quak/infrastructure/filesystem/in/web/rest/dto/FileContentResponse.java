package edu.kit.quak.infrastructure.filesystem.in.web.rest.dto;

import java.util.Arrays;

public record FileContentResponse(byte[] content) {
    @Override
    public boolean equals(Object o) {
        return o instanceof FileContentResponse(byte[] otherContent) && Arrays.equals(content, otherContent);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(content);
    }

    @Override
    public String toString() {
        return "FileContentResponse[content=" + Arrays.toString(content) + "]";
    }
}
