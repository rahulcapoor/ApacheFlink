import { Box, Paper, Typography } from '@mui/material';
import type { MetricsSnapshot } from '../api';

function Kpi({ label, value, accent }: { label: string; value: string; accent?: string }) {
  return (
    <Paper sx={{ p: 2, minWidth: 140, flex: 1 }}>
      <Typography variant="caption" color="text.secondary">
        {label}
      </Typography>
      <Typography variant="h5" sx={{ color: accent, fontWeight: 700 }}>
        {value}
      </Typography>
    </Paper>
  );
}

export default function MetricsBar({ metrics }: { metrics: MetricsSnapshot | null }) {
  const m = metrics;
  return (
    <Box sx={{ display: 'flex', gap: 2, flexWrap: 'wrap' }}>
      <Kpi label="Producer rate" value={`${(m?.producerRatePerSec ?? 0).toFixed(1)}/s`} accent="#ff6600" />
      <Kpi label="Consumer rate" value={`${(m?.consumerRatePerSec ?? 0).toFixed(1)}/s`} />
      <Kpi label="Sink rate" value={`${(m?.sinkRatePerSec ?? 0).toFixed(1)}/s`} accent="#3fb950" />
      <Kpi label="Sent total" value={`${m?.producerSentTotal ?? 0}`} />
      <Kpi label="Inserted total" value={`${m?.insertedTotal ?? 0}`} />
      <Kpi label="DLQ" value={`${m?.dlqTotal ?? 0}`} accent="#f85149" />
      <Kpi label="Avg publish" value={`${Math.round(m?.avgPublishLatencyMs ?? 0)} ms`} />
    </Box>
  );
}
