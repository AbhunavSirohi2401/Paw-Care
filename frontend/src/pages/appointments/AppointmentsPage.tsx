import { Box, Button, Card, CardContent, Dialog, DialogActions, DialogContent, DialogTitle, Rating, Stack, Tab, Tabs, TextField, Typography } from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../../services/api';
import { toast } from '../../store/toast';
import type { Appointment } from '../../types';
import PageHeader from '../../components/common/PageHeader';
import StatusChip from '../../components/common/StatusChip';
import EmptyState from '../../components/common/EmptyState';
import ConfirmDialog from '../../components/common/ConfirmDialog';
import { Loading } from '../../components/common/Loading';
import { fmtDateTime, inr, label } from '../../utils/format';
import SlotPicker from './SlotPicker';

const ACTIVE = ['PENDING', 'CONFIRMED', 'RESCHEDULED'];

export default function AppointmentsPage() {
  const qc = useQueryClient();
  const [tab, setTab] = useState(0);
  const [cancel, setCancel] = useState<Appointment | null>(null);
  const [resched, setResched] = useState<Appointment | null>(null);
  const [review, setReview] = useState<Appointment | null>(null);
  const [slot, setSlot] = useState('');
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const list = useQuery({ queryKey: ['appointments', 'owner'], queryFn: () => api.appointments('owner') });
  const refresh = () => qc.invalidateQueries({ queryKey: ['appointments'] });
  const act = useMutation({
    mutationFn: (v: { id: string; action: string; body?: unknown }) => api.apptAction(v.id, v.action, v.body),
    onSuccess: () => { refresh(); toast.success('Updated'); }, onError: toast.error,
  });

  const upcoming = (list.data ?? []).filter((a) => ACTIVE.includes(a.status)).sort((a, b) => a.startTime.localeCompare(b.startTime));
  const past = (list.data ?? []).filter((a) => !ACTIVE.includes(a.status));
  const shown = tab === 0 ? upcoming : past;

  return (
    <Box>
      <PageHeader title="My appointments" actions={<Button component={Link} to="/doctors" variant="contained">Book new</Button>} />
      <Tabs value={tab} onChange={(_, v) => setTab(v)} sx={{ mb: 2 }}><Tab label={`Upcoming (${upcoming.length})`} /><Tab label={`History (${past.length})`} /></Tabs>
      {list.isLoading ? <Loading /> : !shown.length ? <EmptyState title={tab === 0 ? 'No upcoming appointments' : 'No past appointments'} /> : (
        <Stack spacing={1.5}>
          {shown.map((a) => (
            <Card key={a.id}><CardContent sx={{ display: 'flex', gap: 2, flexWrap: 'wrap', alignItems: 'center' }}>
              <Box sx={{ flexGrow: 1, minWidth: 220 }}>
                <Typography fontWeight={600}>{a.petName} with Dr. {a.doctorName}</Typography>
                <Typography color="text.secondary">{fmtDateTime(a.startTime)} - {label(a.consultationType)} - {inr(a.fee)}</Typography>
                {a.reason && <Typography variant="body2">Reason: {a.reason}</Typography>}
                {a.doctorNotes && <Typography variant="body2" sx={{ mt: 0.5 }}>Doctor's notes: {a.doctorNotes}</Typography>}
                {a.cancelReason && <Typography variant="body2" color="error">Note: {a.cancelReason}</Typography>}
              </Box>
              <StatusChip status={a.status} />
              {ACTIVE.includes(a.status) && <>
                <Button onClick={() => { setSlot(''); setResched(a); }}>Reschedule</Button>
                <Button color="error" onClick={() => setCancel(a)}>Cancel</Button>
              </>}
              {a.status === 'COMPLETED' && !a.reviewed && <Button variant="outlined" onClick={() => setReview(a)}>Rate visit</Button>}
              {a.status === 'COMPLETED' && <Button component={Link} to={`/pets/${a.petId}`}>Health record</Button>}
            </CardContent></Card>
          ))}
        </Stack>
      )}
      <ConfirmDialog open={!!cancel} title="Cancel appointment?" withReason danger confirmText="Cancel appointment"
        message="The doctor will be notified. Paid appointments are marked for refund."
        onClose={() => setCancel(null)} onConfirm={(reason) => { act.mutate({ id: cancel!.id, action: 'cancel', body: { reason } }); setCancel(null); }} />
      <Dialog open={!!resched} onClose={() => setResched(null)} fullWidth maxWidth="sm">
        <DialogTitle>Pick a new time</DialogTitle>
        <DialogContent>{resched && <SlotPicker doctorId={resched.doctorId} type={resched.consultationType} value={slot} onChange={setSlot} />}</DialogContent>
        <DialogActions>
          <Button onClick={() => setResched(null)}>Back</Button>
          <Button variant="contained" disabled={!slot} onClick={() => { act.mutate({ id: resched!.id, action: 'reschedule', body: { startTime: slot } }); setResched(null); }}>Reschedule</Button>
        </DialogActions>
      </Dialog>
      <Dialog open={!!review} onClose={() => setReview(null)} fullWidth maxWidth="xs">
        <DialogTitle>Rate your visit</DialogTitle>
        <DialogContent>
          <Rating value={rating} onChange={(_, v) => setRating(v ?? 5)} size="large" />
          <TextField label="Comment (optional)" multiline minRows={3} value={comment} onChange={(e) => setComment(e.target.value)} sx={{ mt: 2 }} />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setReview(null)}>Back</Button>
          <Button variant="contained" onClick={async () => {
            try { await api.review(review!.id, { rating, comment }); toast.success('Thanks for your review'); refresh(); } catch (e) { toast.error(e); }
            setReview(null); setComment('');
          }}>Submit</Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
