import { useCallback, useEffect, useMemo, useState } from 'react';
import { AgGridReact } from 'ag-grid-react';
import type { ColDef } from 'ag-grid-community';
import { Box, Button, Paper, TextField } from '@mui/material';
import { getRecords, type ShipmentRecord } from '../api';

export default function RecordsGrid() {
  const [rows, setRows] = useState<ShipmentRecord[]>([]);
  const [shipmentId, setShipmentId] = useState('');
  const [eventId, setEventId] = useState('');
  const [trackingNumber, setTrackingNumber] = useState('');

  const load = useCallback(async () => {
    try {
      setRows(await getRecords({ shipmentId, eventId, trackingNumber, limit: 200 }));
    } catch {
      /* monitoring service unreachable */
    }
  }, [shipmentId, eventId, trackingNumber]);

  useEffect(() => {
    void load();
    const id = setInterval(() => void load(), 3000);
    return () => clearInterval(id);
  }, [load]);

  const columnDefs = useMemo<ColDef<ShipmentRecord>[]>(
    () => [
      { field: 'eventId', headerName: 'Event ID', flex: 1, minWidth: 220 },
      { field: 'shipmentId', headerName: 'Shipment', width: 130 },
      { field: 'trackingNumber', headerName: 'Tracking', width: 150 },
      { field: 'status', headerName: 'Status', width: 130 },
      { field: 'origin', headerName: 'Origin', width: 90 },
      { field: 'destination', headerName: 'Dest', width: 100 },
      { field: 'processedTimestamp', headerName: 'Inserted', flex: 1, minWidth: 200 },
    ],
    [],
  );

  return (
    <Paper sx={{ p: 2 }}>
      <Box sx={{ display: 'flex', gap: 1, mb: 2, flexWrap: 'wrap' }}>
        <TextField size="small" label="Shipment ID" value={shipmentId} onChange={(e) => setShipmentId(e.target.value)} />
        <TextField size="small" label="Event ID" value={eventId} onChange={(e) => setEventId(e.target.value)} />
        <TextField size="small" label="Tracking #" value={trackingNumber} onChange={(e) => setTrackingNumber(e.target.value)} />
        <Button variant="contained" onClick={() => void load()}>
          Search
        </Button>
      </Box>
      <div className="ag-theme-quartz-dark" style={{ height: 520, width: '100%' }}>
        <AgGridReact<ShipmentRecord> rowData={rows} columnDefs={columnDefs} />
      </div>
    </Paper>
  );
}
