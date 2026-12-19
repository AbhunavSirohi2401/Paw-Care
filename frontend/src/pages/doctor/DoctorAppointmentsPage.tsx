import { Alert, Box, Button, Card, CardContent, Stack, Tab, Tabs, Typography } from '@mui/material';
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
import CompleteDialog from './CompleteDialog';

const TABS = [
  { label: 'Requests', test: (a: Appointment) => ['PENDING', 'RESCHEDULED'].includes(a.status) },
  { label: 'Today', test: (a: Appointment) => new Date(a.startTime).toDateString() === new Date().toDateString() && ['CONFIRMED', 'PENDING', 'RESCHEDULED'].includes(a.status) },
  { label: 'Upcoming', test: (a: Appointment) => a.status === 'CONFIRMED' },
  { label: 'Completed', test: (a: Appointment) => a.status === 'COMPLETED' },
  { label: 'Cancelled', test: (a: Appointment) => ['CANCELLED', 'REJECTED', 'NO_SHOW'].includes(a.status) },
];

export default function DoctorAppointmentsPage() {
  const qc = useQueryClient();
  const [tab, setTab] = useState(0);
  const [reject, setReject] = useState<Appointment | null>(null);
  const [complete, setComplete] = useState<Appointment | null>(null);
  const me = useQuery({ queryKey: ['doctor', 'me'], queryFn: () => api.doctor('me') });
  const list = useQuery({ queryKey: ['appointments', 'doctor'], queryFn: () => api.appointments('doctor') });
  const act = useMutation({
    mutationFn: (v: { id: string; action: string; body?: unknown }) => api.apptAction(v.id, v.action, v.body),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['appointments'] }); toast.success('Updated'); }, onError: toast.error,
  });
  const all = (list.data ?? []).slice().sort((a, b) => a.startTime.localeCompare(b.startTime));
  const shown = all.filter(TABS[tab].test);
  const earnings = all.filter((a) => a.status === 'COMPLETED').reduce((s, a) => s + Number(a.fee), 0);

  return (
    <Box>
      <PageHeader title="Doctor appointments" subtitle={`Completed consultations: ${all.filter((a) => a.status === 'COMPLETED').length} - Earnings ${inr(earnings)}`}
        actions={<Button component={Link} to="/doctor/profile">Edit hours</Button>} />
      {me.data && me.data.doctor.verificationStatus !== 'VERIFIED' && (
        <Alert severity="warning" sx={{ mb: 2 }}>Your profile is {me.data.doctor.verificationStatus.toLowerCase()}. You will be bookable after PawCare verifies your registration.</Alert>
      )}
      {me.error && <Alert severity="info" sx={{ mb: 2 }} action={<Button component={Link} to="/doctor/profile">Create profile</Button>}>Create your doctor profile to start receiving appointments.</Alert>}
      <Tabs value={tab} onChange={(_, v) => setTab(v)} variant="scrollable" sx={{ mb: 2 }}>
        {TABS.map((t) => <Tab key={t.label} label={`${t.label} (${all.filter(t.test).length})`} />)}
      </Tabs>
      {list.isLoading ? <Loading /> : !shown.length ? <EmptyState title="Nothing here" /> : (
        <Stack spacing={1.5}>{shown.map((a) => (
          <Card key={a.id}><CardContent sx={{ display: 'flex', gap: 2, flexWrap: 'wrap', alignItems: 'center' }}>
            <Box sx={{ flexGrow: 1, minWidth: 220 }}>
              <Typography fontWeight={600}>{a.petName} - {a.ownerName}</Typography>
              <Typography color="text.secondary">{fmtDateTime(a.startTime)} - {label(a.consultationType)} - {inr(a.fee)}</Typography>
              {a.reason && <Typography variant="body2">Reason: {a.reason}</Typography>}
            </Box>
            <StatusChip status={a.status} />
            <Button component={Link} to={`/pets/${a.petId}`}>Pet history</Button>
            {['PENDING', 'RESCHEDULED'].includes(a.status) && <>
              <Button variant="contained" onClick={() => act.mutate({ id: a.id, action: 'confirm' })}>Confirm</Button>
              <Button color="error" onClick={() => setReject(a)}>Decline</Button>
            </>}
            {['CONFIRMED'].includes(a.status) && <>
              <Button variant="contained" onClick={() => setComplete(a)}>Complete</Button>
              <Button color="warning" onClick={() => act.mutate({ id: a.id, action: 'no-show' })}>No-show</Button>
              <Button color="error" onClick={() => act.mutate({ id: a.id, action: 'cancel', body: { reason: 'Cancelled by doctor' } })}>Cancel</Button>
            </>}
          </CardContent></Card>
        ))}</Stack>
      )}
      <ConfirmDialog open={!!reject} title="Decline this request?" withReason danger confirmText="Decline" onClose={() => setReject(null)}
        onConfirm={(reason) => { act.mutate({ id: reject!.id, action: 'reject', body: { reason } }); setReject(null); }} />
      <CompleteDialog appt={complete} onClose={() => setComplete(null)}
        onSubmit={async (b) => { await act.mutateAsync({ id: complete!.id, action: 'complete', body: b }); setComplete(null); }} />
    </Box>
  );
}
