import axios from 'axios';

const BASE = (import.meta.env.VITE_MONITOR_API as string | undefined) ?? 'http://localhost:8096';

export interface MetricsSnapshot {
  producerSentTotal: number;
  producerFailedTotal: number;
  producerRatePerSec: number;
  insertedTotal: number;
  sinkRatePerSec: number;
  consumerRatePerSec: number;
  dlqTotal: number;
  avgPublishLatencyMs: number;
  asOf: string;
}

export interface ShipmentRecord {
  eventId: string | null;
  shipmentId: string | null;
  trackingNumber: string | null;
  origin: string | null;
  destination: string | null;
  status: string | null;
  weight: number | null;
  serviceType: string | null;
  eventTimestamp: string | null;
  processedTimestamp: string | null;
  processingVersion: string | null;
}

export interface DlqRow {
  id: number;
  eventId: string | null;
  shipmentId: string | null;
  failureType: string | null;
  reason: string | null;
  payload: string | null;
  partitionId: string | null;
  failedTime: string | null;
  replayCount: number;
  lastReplayed: string | null;
}

export interface TraceStage {
  name: string;
  at: string;
}

export interface TraceView {
  eventId: string | null;
  shipmentId: string | null;
  publishedAt: string | null;
  consumedAt: string | null;
  transformedAt: string | null;
  insertedAt: string | null;
  producerLatencyMs: number | null;
  endToEndLatencyMs: number | null;
  status: string;
  stages: TraceStage[];
  found: boolean;
}

export interface TopologyNode {
  id: string;
  label: string;
  count: number;
  ratePerSec: number;
}

export interface TopologyEdge {
  from: string;
  to: string;
  throughputPerSec: number;
}

export interface TopologyView {
  nodes: TopologyNode[];
  edges: TopologyEdge[];
}

export interface FlinkStatus {
  available: boolean;
  jobName: string | null;
  state: string;
  parallelism: number | null;
  detail: string;
}

const http = axios.create({ baseURL: BASE, timeout: 8000 });

export const getMetrics = () => http.get<MetricsSnapshot>('/api/monitor/metrics').then((r) => r.data);
export const getTopology = () => http.get<TopologyView>('/api/monitor/topology').then((r) => r.data);
export const getFlink = () => http.get<FlinkStatus>('/api/monitor/flink').then((r) => r.data);

export const getRecords = (params: {
  shipmentId?: string;
  eventId?: string;
  trackingNumber?: string;
  limit?: number;
}) => http.get<ShipmentRecord[]>('/api/monitor/records', { params }).then((r) => r.data);

export const getDlq = (failureType?: string, limit = 200) =>
  http.get<DlqRow[]>('/api/monitor/dlq', { params: { failureType, limit } }).then((r) => r.data);

export const replayDlq = (id: number) =>
  http.post<{ dlqId: number; replayed: boolean }>(`/api/monitor/dlq/${id}/replay`).then((r) => r.data);

export const getTrace = (query: string) =>
  http.get<TraceView>('/api/monitor/trace', { params: { query } }).then((r) => r.data);
