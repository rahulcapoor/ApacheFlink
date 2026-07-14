import { useCallback, useEffect, useMemo, useState } from 'react';
import { AgGridReact } from 'ag-grid-react';
import type { ColDef, ICellRendererParams } from 'ag-grid-community';
import { Button, Paper } from '@mui/material';
import { getDlq, replayDlq, type DlqRow } from '../api';

export default function DlqGrid() {
  const [rows, setRows] = useState<DlqRow[]>([]);

  const load = useCallback(async () => {
    try {
      setRows(await getDlq(undefined, 200));
    } catch {
      /* monitoring service unreachable */
    }
  }, []);

  useEffect(() => {
    void load();
    const id = setInterval(() => void load(), 4000);
    return () => clearInterval(id);
  }, [load]);

  const onReplay = useCallback(
    async (id: number) => {
      await replayDlq(id);
      void load();
    },
    [load],
  );

  const columnDefs = useMemo<ColDef<DlqRow>[]>(
    () => [
      { field: 'failureType', headerName: 'Type', width: 160 },
      { field: 'shipmentId', headerName: 'Shipment', width: 130 },
      { field: 'reason', headerName: 'Reason', flex: 1, minWidth: 200 },
      { field: 'failedTime', headerName: 'Failed', width: 210 },
      { field: 'replayCount', headerName: 'Replays', width: 100 },
      {
        headerName: 'Action',
        width: 120,
        cellRenderer: (p: ICellRendererParams<DlqRow>) => (
          <Button size="small" variant="outlined" onClick={() => p.data && void onReplay(p.data.id)}>
            Replay
          </Button>
        ),
      },
    ],
    [onReplay],
  );

  return (
    <Paper sx={{ p: 2 }}>
      <div className="ag-theme-quartz-dark" style={{ height: 560, width: '100%' }}>
        <AgGridReact<DlqRow> rowData={rows} columnDefs={columnDefs} />
      </div>
    </Paper>
  );
}
