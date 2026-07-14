package com.fedex.etl.checkpoint;

import com.fedex.etl.config.PostgresConfig;
import com.fedex.etl.exception.EtlException;
import java.io.Serializable;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * PostgreSQL-backed {@link CheckpointStore}. Offsets live in the
 * {@code flink_job_checkpoint} table and are upserted monotonically (never move
 * backwards) via {@code ON CONFLICT ... GREATEST(...)}.
 *
 * <p>Serializable so it can be constructed inside Flink operators.
 */
public final class PostgresCheckpointStore implements CheckpointStore, Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = LoggerFactory.getLogger(PostgresCheckpointStore.class);

    private static final String LOAD_SQL =
            "SELECT partition, last_offset FROM flink_job_checkpoint "
                    + "WHERE job_name = ? AND topic = ?";

    private static final String UPSERT_SQL =
            "INSERT INTO flink_job_checkpoint (job_name, topic, partition, last_offset, updated_at) "
                    + "VALUES (?, ?, ?, ?, now()) "
                    + "ON CONFLICT (job_name, topic, partition) DO UPDATE SET "
                    + "last_offset = GREATEST(flink_job_checkpoint.last_offset, EXCLUDED.last_offset), "
                    + "updated_at = now()";

    private final PostgresConfig config;

    public PostgresCheckpointStore(PostgresConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public Map<Integer, Long> loadOffsets(String jobName, String topic) {
        Map<Integer, Long> offsets = new HashMap<>();
        try (Connection connection = openConnection();
                PreparedStatement statement = connection.prepareStatement(LOAD_SQL)) {
            statement.setString(1, jobName);
            statement.setString(2, topic);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    offsets.put(rs.getInt("partition"), rs.getLong("last_offset"));
                }
            }
        } catch (SQLException e) {
            throw new EtlException("Failed to load checkpoint offsets for job " + jobName, e);
        }
        LOG.info("Loaded {} partition checkpoints for job '{}' topic '{}'", offsets.size(), jobName, topic);
        return offsets;
    }

    @Override
    public void saveOffsets(String jobName, String topic, Map<Integer, Long> offsets) {
        if (offsets == null || offsets.isEmpty()) {
            return;
        }
        try (Connection connection = openConnection();
                PreparedStatement statement = connection.prepareStatement(UPSERT_SQL)) {
            connection.setAutoCommit(false);
            for (Map.Entry<Integer, Long> entry : offsets.entrySet()) {
                statement.setString(1, jobName);
                statement.setString(2, topic);
                statement.setInt(3, entry.getKey());
                statement.setLong(4, entry.getValue());
                statement.addBatch();
            }
            statement.executeBatch();
            connection.commit();
        } catch (SQLException e) {
            throw new EtlException("Failed to save checkpoint offsets for job " + jobName, e);
        }
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(config.jdbcUrl(), config.user(), config.password());
    }
}
