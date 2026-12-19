import { Alert, Box, Button, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { useMemo, useState } from 'react';
import { api } from '../../services/api';
import { isoDay } from '../../utils/format';

export default function SlotPicker({ doctorId, type, value, onChange }: { doctorId: string; type: string; value: string; onChange: (s: string) => void }) {
  const [day, setDay] = useState(isoDay(1));
  const days = useMemo(() => Array.from({ length: 14 }, (_, i) => isoDay(i)), []);
  const slots = useQuery({ queryKey: ['slots', doctorId, day, type], queryFn: () => api.slots(doctorId, day, type) });
  return (
    <Box>
      <Box sx={{ display: 'flex', gap: 1, overflowX: 'auto', pb: 1, mb: 1 }}>
        {days.map((x) => {
          const dt = new Date(x + 'T00:00:00');
          return (
            <Button key={x} size="small" variant={x === day ? 'contained' : 'outlined'} onClick={() => { setDay(x); onChange(''); }}
              sx={{ minWidth: 56, flexDirection: 'column', lineHeight: 1.2 }}>
              <span style={{ fontSize: 11 }}>{dt.toLocaleDateString('en-IN', { weekday: 'short' })}</span>
              <span style={{ fontWeight: 700 }}>{dt.getDate()}</span>
            </Button>
          );
        })}
      </Box>
      {slots.isLoading ? <Typography>Loading...</Typography> : !slots.data?.length ? <Alert severity="warning">No free slots on this day.</Alert> : (
        <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(84px, 1fr))', gap: 1 }}>
          {slots.data.map((s) => (
            <Button key={s.start} size="small" variant={value === s.start ? 'contained' : 'outlined'} onClick={() => onChange(s.start)}>
              {new Date(s.start).toLocaleTimeString('en-IN', { timeZone: 'Asia/Kolkata', hour: 'numeric', minute: '2-digit' })}
            </Button>
          ))}
        </Box>
      )}
    </Box>
  );
}
