package com.fedex.monitor.service;

import com.fedex.monitor.dao.MonitoringDao;
import com.fedex.monitor.model.MonitorModels.MetricsSnapshot;
import com.fedex.monitor.model.MonitorModels.TopologyEdge;
import com.fedex.monitor.model.MonitorModels.TopologyNode;
import com.fedex.monitor.model.MonitorModels.TopologyView;
import java.util.List;
import org.springframework.stereotype.Service;

/** Builds the live pipeline topology (node counters + inter-node throughput). */
@Service
public class TopologyService {

    private final MonitoringDao dao;

    public TopologyService(MonitoringDao dao) {
        this.dao = dao;
    }

    public TopologyView topology() {
        MetricsSnapshot m = dao.metrics();
        List<TopologyNode> nodes =
                List.of(
                        new TopologyNode("producer", "Producer", m.producerSentTotal(), m.producerRatePerSec()),
                        new TopologyNode("eventhub", "Event Hub", m.producerSentTotal(), m.producerRatePerSec()),
                        new TopologyNode("flink", "Flink", m.insertedTotal(), m.sinkRatePerSec()),
                        new TopologyNode("postgres", "PostgreSQL", m.insertedTotal(), m.sinkRatePerSec()));
        List<TopologyEdge> edges =
                List.of(
                        new TopologyEdge("producer", "eventhub", m.producerRatePerSec()),
                        new TopologyEdge("eventhub", "flink", m.consumerRatePerSec()),
                        new TopologyEdge("flink", "postgres", m.sinkRatePerSec()));
        return new TopologyView(nodes, edges);
    }
}
