import { Box, Paper, Typography } from '@mui/material';
import type { TopologyView as Topo } from '../api';

export default function TopologyView({ topology }: { topology: Topo | null }) {
  const nodes = topology?.nodes ?? [];
  const edges = topology?.edges ?? [];
  const edgeRate = (from: string, to: string) =>
    edges.find((e) => e.from === from && e.to === to)?.throughputPerSec ?? 0;

  return (
    <Paper sx={{ p: 2 }}>
      <Typography variant="subtitle2" color="text.secondary" gutterBottom>
        Live Topology
      </Typography>
      <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, flexWrap: 'wrap' }}>
        {nodes.map((n, i) => (
          <Box key={n.id} sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
            <Box
              sx={{
                p: 2,
                border: '1px solid #24333f',
                borderRadius: 2,
                minWidth: 120,
                textAlign: 'center',
                background: '#0d151d',
              }}
            >
              <Typography variant="body2">{n.label}</Typography>
              <Typography variant="h6" sx={{ fontWeight: 700 }}>
                {n.count}
              </Typography>
              <Typography variant="caption" color="text.secondary">
                {n.ratePerSec.toFixed(1)}/s
              </Typography>
            </Box>
            {i < nodes.length - 1 && (
              <Box sx={{ textAlign: 'center', color: '#8b9aa8', px: 0.5 }}>
                <div style={{ fontSize: 20 }}>→</div>
                <Typography variant="caption">
                  {edgeRate(n.id, nodes[i + 1].id).toFixed(1)}/s
                </Typography>
              </Box>
            )}
          </Box>
        ))}
      </Box>
    </Paper>
  );
}
