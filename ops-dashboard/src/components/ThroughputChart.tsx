import { Paper, Typography } from '@mui/material';
import {
  CartesianGrid,
  Legend,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';

export interface Point {
  t: string;
  producer: number;
  consumer: number;
  sink: number;
}

export default function ThroughputChart({ history }: { history: Point[] }) {
  return (
    <Paper sx={{ p: 2, height: 320 }}>
      <Typography variant="subtitle2" color="text.secondary" gutterBottom>
        Throughput (events/sec)
      </Typography>
      <ResponsiveContainer width="100%" height="88%">
        <LineChart data={history}>
          <CartesianGrid strokeDasharray="3 3" stroke="#24333f" />
          <XAxis dataKey="t" stroke="#8b9aa8" fontSize={11} minTickGap={40} />
          <YAxis stroke="#8b9aa8" fontSize={11} />
          <Tooltip contentStyle={{ background: '#17222e', border: '1px solid #24333f' }} />
          <Legend />
          <Line type="monotone" dataKey="producer" stroke="#ff6600" dot={false} isAnimationActive={false} />
          <Line type="monotone" dataKey="consumer" stroke="#58a6ff" dot={false} isAnimationActive={false} />
          <Line type="monotone" dataKey="sink" stroke="#3fb950" dot={false} isAnimationActive={false} />
        </LineChart>
      </ResponsiveContainer>
    </Paper>
  );
}
