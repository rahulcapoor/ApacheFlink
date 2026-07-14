import { useEffect, useState } from 'react';
import { AppBar, Box, Chip, Container, Tab, Tabs, Toolbar, Typography } from '@mui/material';
import { usePolling } from './usePolling';
import { getMetrics, getTopology } from './api';
import MetricsBar from './components/MetricsBar';
import ThroughputChart, { type Point } from './components/ThroughputChart';
import TopologyView from './components/TopologyView';
import RecordsGrid from './components/RecordsGrid';
import TracePanel from './components/TracePanel';
import DlqGrid from './components/DlqGrid';
import FlinkPanel from './components/FlinkPanel';

const MAX_POINTS = 60;

export default function App() {
  const { data: metrics, error } = usePolling(getMetrics, 2000);
  const { data: topology } = usePolling(getTopology, 2000);
  const [tab, setTab] = useState(0);
  const [history, setHistory] = useState<Point[]>([]);

  useEffect(() => {
    if (!metrics) return;
    setHistory((prev) => {
      const point: Point = {
        t: new Date(metrics.asOf).toLocaleTimeString(),
        producer: Number(metrics.producerRatePerSec.toFixed(2)),
        consumer: Number(metrics.consumerRatePerSec.toFixed(2)),
        sink: Number(metrics.sinkRatePerSec.toFixed(2)),
      };
      return [...prev, point].slice(-MAX_POINTS);
    });
  }, [metrics]);

  return (
    <Box>
      <AppBar position="static" color="transparent" elevation={0} sx={{ borderBottom: '1px solid #24333f' }}>
        <Toolbar>
          <Typography variant="h6" sx={{ flexGrow: 1 }}>
            <span style={{ color: '#4d148c', fontWeight: 800 }}>FedEx</span> Operations Dashboard
          </Typography>
          <Chip size="small" label={error ? 'DISCONNECTED' : 'LIVE · 2s'} color={error ? 'error' : 'success'} />
        </Toolbar>
        <Tabs value={tab} onChange={(_, v) => setTab(v)} sx={{ px: 2 }}>
          <Tab label="Overview" />
          <Tab label="Database" />
          <Tab label="Event Trace" />
          <Tab label="Dead Letter" />
          <Tab label="Flink" />
        </Tabs>
      </AppBar>

      <Container maxWidth="xl" sx={{ py: 3 }}>
        {tab === 0 && (
          <Box sx={{ display: 'flex', flexDirection: 'column', gap: 3 }}>
            <MetricsBar metrics={metrics} />
            <TopologyView topology={topology} />
            <ThroughputChart history={history} />
          </Box>
        )}
        {tab === 1 && <RecordsGrid />}
        {tab === 2 && <TracePanel />}
        {tab === 3 && <DlqGrid />}
        {tab === 4 && <FlinkPanel />}
      </Container>
    </Box>
  );
}
