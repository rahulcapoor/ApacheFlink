import axios from 'axios';

const BASE = (import.meta.env.VITE_PRODUCER_API as string | undefined) ?? 'http://localhost:8095';

export interface PublishResult {
  eventId: string;
  shipmentId: string;
  partition: number;
  status: string;
  latencyMs: number;
}

export interface StreamStatus {
  running: boolean;
  ratePerSecond: number;
}

export async function publish(count: number): Promise<PublishResult[]> {
  const { data } = await axios.post<PublishResult[]>(`${BASE}/api/producer/publish?count=${count}`);
  return data;
}

export async function publishCustom(payload: unknown): Promise<PublishResult> {
  const { data } = await axios.post<PublishResult>(`${BASE}/api/producer/publish/custom`, payload);
  return data;
}

export async function startStream(ratePerSecond: number): Promise<StreamStatus> {
  const { data } = await axios.post<StreamStatus>(
    `${BASE}/api/producer/stream/start?ratePerSecond=${ratePerSecond}`,
  );
  return data;
}

export async function stopStream(): Promise<StreamStatus> {
  const { data } = await axios.post<StreamStatus>(`${BASE}/api/producer/stream/stop`);
  return data;
}

export async function streamStatus(): Promise<StreamStatus> {
  const { data } = await axios.get<StreamStatus>(`${BASE}/api/producer/stream/status`);
  return data;
}

export async function sample(): Promise<Record<string, unknown>> {
  const { data } = await axios.get<Record<string, unknown>>(`${BASE}/api/producer/sample`);
  return data;
}
