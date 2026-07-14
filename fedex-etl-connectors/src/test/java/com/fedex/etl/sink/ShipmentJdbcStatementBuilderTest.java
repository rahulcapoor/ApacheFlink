package com.fedex.etl.sink;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.fedex.etl.domain.ProcessedShipmentEvent;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ShipmentJdbcStatementBuilderTest {

    private final ShipmentJdbcStatementBuilder builder = new ShipmentJdbcStatementBuilder();

    @Test
    void bindsAllColumnsInOrder() throws SQLException {
        Instant eventTs = Instant.parse("2026-07-10T08:30:00Z");
        Instant processedTs = Instant.parse("2026-07-10T08:30:05Z");
        ProcessedShipmentEvent event =
                new ProcessedShipmentEvent(
                        "evt-1", "FDX1", "T1", "MEM", "DFW", "IN_TRANSIT", 15.5, "GROUND",
                        eventTs, "MEM_HUB", processedTs, "1.0.0");

        PreparedStatement statement = mock(PreparedStatement.class);
        builder.accept(statement, event);

        verify(statement).setString(1, "evt-1");
        verify(statement).setString(2, "FDX1");
        verify(statement).setString(3, "T1");
        verify(statement).setString(4, "MEM");
        verify(statement).setString(5, "DFW");
        verify(statement).setString(6, "IN_TRANSIT");
        verify(statement).setDouble(7, 15.5);
        verify(statement).setString(8, "GROUND");
        verify(statement).setString(9, "MEM_HUB");
        verify(statement).setTimestamp(10, Timestamp.from(eventTs));
        verify(statement).setTimestamp(11, Timestamp.from(processedTs));
        verify(statement).setString(12, "1.0.0");
    }

    @Test
    void bindsNullWeightAsSqlNull() throws SQLException {
        ProcessedShipmentEvent event =
                new ProcessedShipmentEvent(
                        "evt-1", "FDX1", "T1", "MEM", "DFW", "CREATED", null, "GROUND",
                        null, "MEM_HUB", Instant.now(), "1.0.0");

        PreparedStatement statement = mock(PreparedStatement.class);
        builder.accept(statement, event);

        verify(statement).setNull(7, Types.NUMERIC);
    }
}
