import { useCallback, useEffect, useState } from 'react';
import {
  publish,
  publishCustom,
  sample,
  startStream,
  stopStream,
  streamStatus,
  type PublishResult,
  type StreamStatus,
} from './api';

export default function App() {
  const [results, setResults] = useState<PublishResult[]>([]);
  const [status, setStatus] = useState<StreamStatus>({ running: false, ratePerSecond: 50 });
  const [rate, setRate] = useState(50);
  const [json, setJson] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [sentTotal, setSentTotal] = useState(0);

  const refreshStatus = useCallback(async () => {
    try {
      setStatus(await streamStatus());
    } catch {
      /* producer service unreachable */
    }
  }, []);

  useEffect(() => {
    void refreshStatus();
    const id = setInterval(() => void refreshStatus(), 3000);
    return () => clearInterval(id);
  }, [refreshStatus]);

  const addResults = (rs: PublishResult[]) => {
    setResults((prev) => [...rs, ...prev].slice(0, 200));
    setSentTotal((n) => n + rs.filter((r) => r.status === 'SUCCESS').length);
  };

  const run = async (fn: () => Promise<void>) => {
    setBusy(true);
    setError(null);
    try {
      await fn();
    } catch (e) {
      setError(e instanceof Error ? e.message : String(e));
    } finally {
      setBusy(false);
    }
  };

  const doPublish = (count: number) =>
    run(async () => {
      addResults(await publish(count));
    });

  const loadSample = () =>
    run(async () => {
      setJson(JSON.stringify(await sample(), null, 2));
    });

  const doCustom = () =>
    run(async () => {
      let payload: unknown;
      try {
        payload = JSON.parse(json);
      } catch {
        throw new Error('Invalid JSON');
      }
      addResults([await publishCustom(payload)]);
    });

  const doStart = () =>
    run(async () => {
      setStatus(await startStream(rate));
    });

  const doStop = () =>
    run(async () => {
      setStatus(await stopStream());
    });

  const avgLatency = results.length
    ? Math.round(results.reduce((s, r) => s + r.latencyMs, 0) / results.length)
    : 0;

  return (
    <div className="app">
      <header className="top">
        <h1>
          <span className="fx">FedEx</span> Producer Console
        </h1>
        <span className={`badge ${status.running ? 'on' : 'off'}`}>
          {status.running ? `STREAMING @ ${status.ratePerSecond}/s` : 'IDLE'}
        </span>
      </header>

      <div className="grid">
        <section className="panel">
          <h2>Event Generator</h2>
          <div className="row">
            <button disabled={busy} onClick={() => doPublish(1)}>
              Send 1
            </button>
            <button disabled={busy} onClick={() => doPublish(10)}>
              Send 10
            </button>
            <button disabled={busy} onClick={() => doPublish(100)}>
              Send 100
            </button>
            <button disabled={busy} className="orange" onClick={() => doPublish(1000)}>
              Send 1000
            </button>
          </div>
          <p className="hint">Each click generates randomized FedEx shipment events with a fresh eventId and publishes them to Event Hub.</p>
        </section>

        <section className="panel">
          <h2>Continuous Stream</h2>
          <div className="row">
            <label className="l">Rate (events/sec)</label>
            <input
              type="number"
              min={1}
              max={5000}
              value={rate}
              onChange={(e) => setRate(Number(e.target.value))}
            />
          </div>
          <div className="row">
            <button disabled={busy || status.running} className="orange" onClick={doStart}>
              Start Streaming
            </button>
            <button disabled={busy || !status.running} className="danger" onClick={doStop}>
              Stop Streaming
            </button>
          </div>
        </section>

        <section className="panel" style={{ gridColumn: '1 / -1' }}>
          <h2>JSON Editor — custom event</h2>
          <textarea
            spellCheck={false}
            value={json}
            placeholder='{"shipmentId":"FDX123456","status":"IN_TRANSIT", ...}'
            onChange={(e) => setJson(e.target.value)}
          />
          <div className="row" style={{ marginTop: 12 }}>
            <button disabled={busy} className="secondary" onClick={loadSample}>
              Load Sample
            </button>
            <button disabled={busy || !json.trim()} onClick={doCustom}>
              Publish Custom
            </button>
          </div>
          <p className="hint">Omit eventId and the service will generate one automatically.</p>
        </section>

        <section className="panel" style={{ gridColumn: '1 / -1' }}>
          <h2>Recent Publishes</h2>
          <div className="stat">
            <div>
              <div className="n">{sentTotal}</div>
              <div className="l">sent this session</div>
            </div>
            <div>
              <div className="n">{avgLatency} ms</div>
              <div className="l">avg publish latency</div>
            </div>
            <div>
              <div className="n">{results.length}</div>
              <div className="l">rows shown</div>
            </div>
          </div>
          {error && <div className="error">⚠ {error}</div>}
          <table style={{ marginTop: 14 }}>
            <thead>
              <tr>
                <th>Event ID</th>
                <th>Shipment</th>
                <th>Partition</th>
                <th>Status</th>
                <th>Latency</th>
              </tr>
            </thead>
            <tbody>
              {results.slice(0, 50).map((r, i) => (
                <tr key={`${r.eventId}-${i}`}>
                  <td className="mono">{r.eventId.slice(0, 8)}…</td>
                  <td>{r.shipmentId}</td>
                  <td>{r.partition >= 0 ? r.partition : '—'}</td>
                  <td className={`status-${r.status}`}>{r.status}</td>
                  <td>{r.latencyMs} ms</td>
                </tr>
              ))}
              {results.length === 0 && (
                <tr>
                  <td colSpan={5} className="hint">
                    No events yet — click a Send button above.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </section>
      </div>
    </div>
  );
}
