package com.fedex.etl.health;

import java.util.Objects;
import java.util.function.Supplier;

/** Adapts an arbitrary supplier into a named {@link HealthCheck}. */
public final class SimpleHealthCheck implements HealthCheck {

    private final String name;
    private final Supplier<HealthCheckResult> probe;

    public SimpleHealthCheck(String name, Supplier<HealthCheckResult> probe) {
        this.name = Objects.requireNonNull(name, "name");
        this.probe = Objects.requireNonNull(probe, "probe");
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public HealthCheckResult check() {
        try {
            return probe.get();
        } catch (RuntimeException e) {
            return HealthCheckResult.down(e.getMessage());
        }
    }
}
