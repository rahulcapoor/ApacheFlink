package com.fedex.etl.health;

/** A named health probe for one component (database, application, Flink, ...). */
public interface HealthCheck {

    String name();

    HealthCheckResult check();
}
