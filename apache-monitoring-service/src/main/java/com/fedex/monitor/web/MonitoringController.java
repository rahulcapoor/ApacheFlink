package com.fedex.monitor.web;

import com.fedex.monitor.dao.MonitoringDao;
import com.fedex.monitor.dao.TraceDao;
import com.fedex.monitor.flink.FlinkClient;
import com.fedex.monitor.model.MonitorModels.DlqRow;
import com.fedex.monitor.model.MonitorModels.FlinkStatus;
import com.fedex.monitor.model.MonitorModels.MetricsSnapshot;
import com.fedex.monitor.model.MonitorModels.ShipmentRecord;
import com.fedex.monitor.model.MonitorModels.TopologyView;
import com.fedex.monitor.model.MonitorModels.TraceView;
import com.fedex.monitor.service.ReplayService;
import com.fedex.monitor.service.TopologyService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** REST API backing the Operations Dashboard. */
@RestController
@RequestMapping("/api/monitor")
public class MonitoringController {

    private final MonitoringDao dao;
    private final TraceDao traceDao;
    private final FlinkClient flinkClient;
    private final ReplayService replayService;
    private final TopologyService topologyService;

    public MonitoringController(
            MonitoringDao dao,
            TraceDao traceDao,
            FlinkClient flinkClient,
            ReplayService replayService,
            TopologyService topologyService) {
        this.dao = dao;
        this.traceDao = traceDao;
        this.flinkClient = flinkClient;
        this.replayService = replayService;
        this.topologyService = topologyService;
    }

    @GetMapping("/records")
    public List<ShipmentRecord> records(
            @RequestParam(required = false) String shipmentId,
            @RequestParam(required = false) String eventId,
            @RequestParam(required = false) String trackingNumber,
            @RequestParam(defaultValue = "100") int limit) {
        return dao.latestRecords(shipmentId, eventId, trackingNumber, Math.min(limit, 1000));
    }

    @GetMapping("/trace")
    public TraceView trace(@RequestParam String query) {
        return traceDao.trace(query.trim());
    }

    @GetMapping("/dlq")
    public List<DlqRow> dlq(
            @RequestParam(required = false) String failureType,
            @RequestParam(defaultValue = "100") int limit) {
        return dao.dlq(failureType, Math.min(limit, 1000));
    }

    @PostMapping("/dlq/{id}/replay")
    public Map<String, Object> replay(@PathVariable long id) {
        boolean replayed = replayService.replay(id);
        return Map.of("dlqId", id, "replayed", replayed);
    }

    @GetMapping("/metrics")
    public MetricsSnapshot metrics() {
        return dao.metrics();
    }

    @GetMapping("/topology")
    public TopologyView topology() {
        return topologyService.topology();
    }

    @GetMapping("/flink")
    public FlinkStatus flink() {
        return flinkClient.status();
    }
}
