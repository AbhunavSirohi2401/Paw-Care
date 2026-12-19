import { Box, Button, Dialog, DialogActions, DialogContent, DialogTitle, Divider, IconButton, MenuItem, TextField, Typography } from '@mui/material';
import Add from '@mui/icons-material/Add';
import Close from '@mui/icons-material/Close';
import { useState } from 'react';
import type { Appointment } from '../../types';
import { isoDay } from '../../utils/format';

type Item = { medicineName: string; dosage: string; frequency: string; duration: string };
type Rem = { title: string; reminderType: string; dueDate: string };

export default function CompleteDialog({ appt, onClose, onSubmit }: { appt: Appointment | null; onClose: () => void; onSubmit: (b: unknown) => Promise<void> }) {
  const [notes, setNotes] = useState('');
  const [diagnosis, setDiagnosis] = useState('');
  const [labs, setLabs] = useState('');
  const [items, setItems] = useState<Item[]>([]);
  const [rems, setRems] = useState<Rem[]>([]);
  const [validDays, setValidDays] = useState(30);
  const [busy, setBusy] = useState(false);

  const submit = async () => {
    setBusy(true);
    try {
      await onSubmit({ notes, diagnosis, recommendedLabTests: labs, prescriptionValidDays: validDays,
        prescriptionItems: items.filter((i) => i.medicineName.trim()), reminders: rems.filter((r) => r.title.trim()) });
      setNotes(''); setDiagnosis(''); setLabs(''); setItems([]); setRems([]);
    } finally { setBusy(false); }
  };

  return (
    <Dialog open={!!appt} onClose={onClose} fullWidth maxWidth="md">
      <DialogTitle>Complete consultation - {appt?.petName}</DialogTitle>
      <DialogContent dividers>
        <Box sx={{ display: 'grid', gap: 2 }}>
          <TextField label="Diagnosis / summary" value={diagnosis} onChange={(e) => setDiagnosis(e.target.value)} />
          <TextField label="Clinical notes *" multiline minRows={3} value={notes} onChange={(e) => setNotes(e.target.value)} />
          <TextField label="Recommended lab tests (optional)" value={labs} onChange={(e) => setLabs(e.target.value)} />
        </Box>
        <Divider sx={{ my: 2 }} />
        <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <Typography variant="subtitle1" fontWeight={600}>Digital prescription</Typography>
          <Button startIcon={<Add />} onClick={() => setItems([...items, { medicineName: '', dosage: '', frequency: '', duration: '' }])}>Add medicine</Button>
        </Box>
        {items.map((it, i) => (
          <Box key={i} sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '2fr 1fr 1fr 1fr auto' }, gap: 1, mt: 1 }}>
            {(['medicineName', 'dosage', 'frequency', 'duration'] as const).map((k) => (
              <TextField key={k} label={k === 'medicineName' ? 'Medicine' : k[0].toUpperCase() + k.slice(1)} value={it[k]}
                onChange={(e) => setItems(items.map((x, j) => (j === i ? { ...x, [k]: e.target.value } : x)))} />
            ))}
            <IconButton onClick={() => setItems(items.filter((_, j) => j !== i))} aria-label="Remove"><Close /></IconButton>
          </Box>
        ))}
        {items.length > 0 && <TextField type="number" label="Prescription valid for (days)" value={validDays} onChange={(e) => setValidDays(Number(e.target.value))} sx={{ mt: 1, maxWidth: 240 }} />}
        <Divider sx={{ my: 2 }} />
        <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <Typography variant="subtitle1" fontWeight={600}>Reminders for the owner</Typography>
          <Button startIcon={<Add />} onClick={() => setRems([...rems, { title: '', reminderType: 'FOLLOW_UP', dueDate: isoDay(14) }])}>Add reminder</Button>
        </Box>
        {rems.map((r, i) => (
          <Box key={i} sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '2fr 1fr 1fr auto' }, gap: 1, mt: 1 }}>
            <TextField label="Title" value={r.title} onChange={(e) => setRems(rems.map((x, j) => (j === i ? { ...x, title: e.target.value } : x)))} />
            <TextField select label="Type" value={r.reminderType} onChange={(e) => setRems(rems.map((x, j) => (j === i ? { ...x, reminderType: e.target.value } : x)))}>
              {['VACCINATION', 'BOOSTER', 'DEWORMING', 'CHECKUP', 'FOLLOW_UP', 'MEDICATION'].map((t) => <MenuItem key={t} value={t}>{t.replace('_', ' ')}</MenuItem>)}
            </TextField>
            <TextField type="date" label="Due" value={r.dueDate} slotProps={{ inputLabel: { shrink: true } }}
              onChange={(e) => setRems(rems.map((x, j) => (j === i ? { ...x, dueDate: e.target.value } : x)))} />
            <IconButton onClick={() => setRems(rems.filter((_, j) => j !== i))} aria-label="Remove"><Close /></IconButton>
          </Box>
        ))}
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>Back</Button>
        <Button variant="contained" disabled={!notes.trim() || busy} onClick={submit}>{busy ? 'Saving...' : 'Complete & save to records'}</Button>
      </DialogActions>
    </Dialog>
  );
}
