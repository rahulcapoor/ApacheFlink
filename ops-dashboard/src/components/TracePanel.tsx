import { useState } from 'react';
import { Box, Button, Chip, Paper, TextField, Typography } from '@mui/material';
import { getTrace, type TraceView } from '../api';

function Metric({ label, value }: { label: string; value: number | null }) {
  return (
    <Box>
      <Typography variant="caption" color="text.secondary">
        {label}
      </Typography>
      <Typography variant="h6">{value == null ? '—' : `${value} ms`}</Typography>
    </Box>
  );
}

export default function TracePanel() {
  const [query, setQuery] = useState('');
  const [trace, setTrace] = useState<TraceView | null>(null);
  const [error, setError] = useState<string | null>(null);

  const search = async () => {
    setError(null);
    try {
      setTrace(await getTrace(query.trim()));
    } catch (e) {
      setError(e instanceof Error ? e.message : String(e));
    }
  };

  return (
    <Paper sx={{ p: 2 }}>
      <Box sx={{ display: 'flex', gap: 1, mb: 2 }}>
        <TextField
          fullWidth
          size="small"
          label="Shipment ID or Event ID"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === 'Enter') void search();
          }}
        />
        <Button variant="contained" onClick={() => void search()} disabled={!query.trim()}>
          Trace
        </Button>
      </Box>

      {error && <Typography color="error">⚠ {error}</Typography>}
      {trace && !trace.found && (
        <Typography color="text.secondary">No record found for “{query}”.</Typography>
      )}

      {trace && trace.found && (
        <Box>
          <Box sx={{ display: 'flex', gap: 1, mb: 2, flexWrap: 'wrap' }}>
            <Chip label={`Event ${trace.eventId ?? '—'}`} />
            <Chip label={`Shipment ${trace.shipmentId ?? '—'}`} color="primary" />
            <Chip label={`Status ${trace.status}`} color="secondary" />
          </Box>
          <table style={{ width: '100%', borderCollapse: 'collapse' }}>
            <tbody>
              {trace.stages.map((s) => (
                <tr key={s.name}>
                  <td style={{ padding: '6px 8px', color: '#8b9aa8', width: 160 }}>{s.name}</td>
                  <td style={{ padding: '6px 8px', fontFamily: 'monospace' }}>
                    {new Date(s.at).toISOString()}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <Box sx={{ display: 'flex', gap: 4, mt: 2 }}>
            <Metric label="Producer latency" value={trace.producerLatencyMs} />
            <Metric label="End-to-end latency" value={trace.endToEndLatencyMs} />
          </Box>
        </Box>
      )}
    </Paper>
  );
}
