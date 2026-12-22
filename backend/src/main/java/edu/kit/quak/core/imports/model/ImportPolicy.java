package edu.kit.quak.core.imports.model;

import java.time.Duration;

public record ImportPolicy(Duration ttl, int maxCodeLength) {}
