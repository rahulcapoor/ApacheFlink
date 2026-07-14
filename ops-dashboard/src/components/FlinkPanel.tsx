import { Box, Chip, Paper, Typography } from '@mui/material';
import { getFlink } from '../api';
import { usePolling } from '../usePolling';

export default function FlinkPanel() {
  const { data } = usePolling(getFlink, 5000);
  return (
    <Paper sx={{ p: 3 }}>
      <Typography variant="subtitle2" color="text.secondary" gutterBottom>
        Flink Job Status
      </Typography>
      <Box sx={{ display: 'flex', gap: 1, alignItems: 'center', mb: 2, flexWrap: 'wrap' }}>
        <Chip
          label={data?.available ? 'CONNECTED' : 'UNAVAILABLE'}
          color={data?.available ? 'success' : 'default'}
        />
        {data?.state && <Chip label={data.state} color="primary" />}
        {data?.jobName && <Chip label={data.jobName} />}
        {data?.parallelism != null && <Chip label={`parallelism ${data.parallelism}`} />}
      </Box>
      <Typography variant="body2" color="text.secondary">
        {data?.detail ?? 'Querying Flink REST…'}
      </Typography>
    </Paper>
  );
}
