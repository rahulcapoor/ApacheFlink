package com.fedex.etl.sink;

import com.fedex.etl.domain.ProcessedShipmentEvent;
import com.fedex.etl.metrics.EtlMetrics;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import org.apache.flink.connector.jdbc.JdbcStatementBuilder;

/**
 * Binds a {@link ProcessedShipmentEvent} to the {@code shipment_events} INSERT
 * prepared statement. Stateless and serializable so Flink can ship it to tasks.
 */
public final class ShipmentJdbcStatementBuilder
        implements JdbcStatementBuilder<ProcessedShipmentEvent> {

    private static final long serialVersionUID = 1L;

    @Override
    public void accept(PreparedStatement statement, ProcessedShipmentEvent event)
            throws SQLException {
        statement.setString(1, event.eventId());
        statement.setString(2, event.shipmentId());
        statement.setString(3, event.trackingNumber());
        statement.setString(4, event.origin());
        statement.setString(5, event.destination());
        statement.setString(6, event.status());
        if (event.weight() == null) {
            statement.setNull(7, Types.NUMERIC);
        } else {
            statement.setDouble(7, event.weight());
        }
        statement.setString(8, event.serviceType());
        statement.setString(9, event.scanLocation());
        statement.setTimestamp(
                10, event.eventTimestamp() == null ? null : Timestamp.from(event.eventTimestamp()));
        statement.setTimestamp(
                11,
                event.processedTimestamp() == null
                        ? null
                        : Timestamp.from(event.processedTimestamp()));
        statement.setString(12, event.processingVersion());
        EtlMetrics.RECORDS_INSERTED.inc();
    }
}
