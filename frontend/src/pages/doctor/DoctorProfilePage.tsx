import { Alert, Box, Button, Card, CardContent, Chip, IconButton, MenuItem, Stack, TextField, Typography } from '@mui/material';
import Add from '@mui/icons-material/Add';
import Close from '@mui/icons-material/Close';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import { toast } from '../../store/toast';
import type { AvailabilityRule } from '../../types';
import PageHeader from '../../components/common/PageHeader';
import StatusChip from '../../components/common/StatusChip';
import { PageLoader } from '../../components/common/Loading';
import FormDialog, { type Field } from '../../components/forms/FormDialog';
import { CONSULT_TYPES, DAYS, fmtDate, inr, isoDay, label } from '../../utils/format';

export default function DoctorProfilePage() {
  const qc = useQueryClient();
  const user = useAuth((s) => s.user);
  const [edit, setEdit] = useState(false);
  const me = useQuery({ queryKey: ['doctor', 'me'], queryFn: () => api.doctor('me'), retry: false });
  const hospitals = useQuery({ queryKey: ['orgs', 'HOSPITAL', 'all'], queryFn: () => api.orgs({ type: 'HOSPITAL', size: 100 }) });
  const d = me.data?.doctor;
  const avail = useQuery({ queryKey: ['availability', d?.id], queryFn: () => api.availability(d!.id), enabled: !!d });
  const [rules, setRules] = useState<AvailabilityRule[]>([]);
  const [block, setBlock] = useState({ date: isoDay(7), reason: '' });
  useEffect(() => { if (avail.data) setRules(avail.data.rules.map((r) => ({ ...r, startTime: r.startTime.slice(0, 5), endTime: r.endTime.slice(0, 5) }))); }, [avail.data]);

  const fields: Field[] = [
    { name: 'fullName', label: 'Full name (without Dr.)', required: true },
    { name: 'qualification', label: 'Qualification', required: true },
    { name: 'registrationNumber', label: 'Veterinary registration number', required: true, helper: 'Verified by PawCare before you go live' },
    { name: 'specialization', label: 'Specialization', required: true },
    { name: 'experienceYears', label: 'Experience (years)', type: 'number', required: true },
    { name: 'hospitalId', label: 'Hospital / clinic', type: 'select', options: (hospitals.data?.content ?? []).map((h) => ({ value: h.id, label: `${h.name} (${h.city})` })) },
    { name: 'city', label: 'City', required: true },
    { name: 'state', label: 'State' },
    { name: 'phone', label: 'Contact phone', type: 'tel' },
    { name: 'slotMinutes', label: 'Appointment length (minutes)', type: 'number', required: true },
    { name: 'consultationTypes', label: 'Consultation types', type: 'multiselect', options: CONSULT_TYPES, required: true },
    { name: 'clinicFee', label: 'In-clinic fee (INR)', type: 'number', required: true },
    { name: 'homeVisitFee', label: 'Home visit fee (INR)', type: 'number' },
    { name: 'onlineFee', label: 'Online fee (INR)', type: 'number' },
    { name: 'languages', label: 'Languages', type: 'multiselect', options: ['English', 'Hindi', 'Bengali', 'Marathi', 'Tamil', 'Telugu', 'Kannada', 'Malayalam', 'Gujarati', 'Punjabi', 'Urdu', 'Odia'] },
    { name: 'bio', label: 'About you', type: 'textarea' },
  ];
  const refresh = () => { qc.invalidateQueries({ queryKey: ['doctor'] }); qc.invalidateQueries({ queryKey: ['availability'] }); };

  if (me.isLoading) return <PageLoader />;

  if (!d) {
    return (
      <Box>
        <PageHeader title="Create your doctor profile" subtitle="Once submitted, PawCare verifies your registration before your profile becomes bookable." />
        <Button variant="contained" onClick={() => setEdit(true)}>Start</Button>
        <FormDialog open={edit} title="Doctor profile" fields={fields} onClose={() => setEdit(false)} submitText="Submit for verification"
          initial={{ fullName: user?.fullName.replace(/^Dr\.?\s*/i, ''), city: user?.city, state: user?.state, phone: user?.phone,
            slotMinutes: 30, consultationTypes: ['IN_CLINIC'], languages: ['English'], experienceYears: 1, clinicFee: 500 }}
          onSubmit={async (v) => { await api.createDoctor(v); refresh(); toast.success('Submitted for verification'); }} />
      </Box>
    );
  }

  const saveRules = async () => {
    try { await api.setAvailability(d.id, rules.map((r) => ({ ...r, startTime: r.startTime + ':00', endTime: r.endTime + ':00' }))); toast.success('Working hours saved'); refresh(); }
    catch (e) { toast.error(e); }
  };

  return (
    <Box>
      <PageHeader title={`Dr. ${d.fullName}`} subtitle={d.specialization} actions={<Button variant="outlined" onClick={() => setEdit(true)}>Edit profile</Button>} />
      {d.verificationStatus !== 'VERIFIED' && (
        <Alert severity={d.verificationStatus === 'REJECTED' ? 'error' : 'warning'} sx={{ mb: 2 }}>
          Verification status: <b>{d.verificationStatus}</b>. {d.verificationNotes}
        </Alert>
      )}
      <Card sx={{ mb: 2 }}><CardContent sx={{ display: 'flex', gap: 3, flexWrap: 'wrap' }}>
        <Box><Typography variant="caption" color="text.secondary">Status</Typography><Box><StatusChip status={d.verificationStatus} /></Box></Box>
        <Box><Typography variant="caption" color="text.secondary">Registration</Typography><Typography>{d.registrationNumber}</Typography></Box>
        <Box><Typography variant="caption" color="text.secondary">Hospital</Typography><Typography>{me.data?.hospitalName ?? 'Independent'}</Typography></Box>
        <Box><Typography variant="caption" color="text.secondary">Fees</Typography><Typography>{inr(d.clinicFee)} / {inr(d.homeVisitFee)} / {inr(d.onlineFee)}</Typography></Box>
        <Box><Typography variant="caption" color="text.secondary">Slot</Typography><Typography>{d.slotMinutes} min</Typography></Box>
        <Box><Typography variant="caption" color="text.secondary">Offers</Typography><Box>{d.consultationTypes.map((t) => <Chip key={t} size="small" label={label(t)} sx={{ mr: 0.5 }} />)}</Box></Box>
      </CardContent></Card>

      <Card sx={{ mb: 2 }}><CardContent>
        <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 1 }}>
          <Typography variant="h6">Weekly working hours</Typography>
          <Stack direction="row" spacing={1}>
            <Button startIcon={<Add />} onClick={() => setRules([...rules, { dayOfWeek: 'MONDAY', startTime: '10:00', endTime: '13:00', consultationType: d.consultationTypes[0] }])}>Add hours</Button>
            <Button variant="contained" onClick={saveRules}>Save hours</Button>
          </Stack>
        </Box>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>Bookable slots are generated automatically from these hours. Breaks = gaps between rows.</Typography>
        {rules.map((r, i) => (
          <Box key={i} sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr 1fr', sm: '1.2fr 1fr 1fr 1.2fr auto' }, gap: 1, mb: 1 }}>
            <TextField select label="Day" value={r.dayOfWeek} onChange={(e) => setRules(rules.map((x, j) => (j === i ? { ...x, dayOfWeek: e.target.value } : x)))}>
              {DAYS.map((x) => <MenuItem key={x} value={x}>{label(x)}</MenuItem>)}
            </TextField>
            <TextField type="time" label="From" value={r.startTime} slotProps={{ inputLabel: { shrink: true } }} onChange={(e) => setRules(rules.map((x, j) => (j === i ? { ...x, startTime: e.target.value } : x)))} />
            <TextField type="time" label="To" value={r.endTime} slotProps={{ inputLabel: { shrink: true } }} onChange={(e) => setRules(rules.map((x, j) => (j === i ? { ...x, endTime: e.target.value } : x)))} />
            <TextField select label="Type" value={r.consultationType} onChange={(e) => setRules(rules.map((x, j) => (j === i ? { ...x, consultationType: e.target.value } : x)))}>
              {d.consultationTypes.map((x) => <MenuItem key={x} value={x}>{label(x)}</MenuItem>)}
            </TextField>
            <IconButton onClick={() => setRules(rules.filter((_, j) => j !== i))} aria-label="Remove"><Close /></IconButton>
          </Box>
        ))}
      </CardContent></Card>

      <Card><CardContent>
        <Typography variant="h6" sx={{ mb: 1 }}>Leave & blocked dates</Typography>
        <Box sx={{ display: 'flex', gap: 1, flexWrap: 'wrap', mb: 2 }}>
          <TextField type="date" label="Date" value={block.date} onChange={(e) => setBlock({ ...block, date: e.target.value })} slotProps={{ inputLabel: { shrink: true } }} sx={{ maxWidth: 200 }} />
          <TextField label="Reason" value={block.reason} onChange={(e) => setBlock({ ...block, reason: e.target.value })} sx={{ maxWidth: 300 }} />
          <Button variant="outlined" onClick={async () => { try { await api.blockDate(d.id, block); toast.success('Date blocked'); refresh(); } catch (e) { toast.error(e); } }}>Block date</Button>
        </Box>
        <Stack direction="row" sx={{ flexWrap: 'wrap', gap: 1 }}>
          {avail.data?.blockedDates.map((b) => (
            <Chip key={b.id} label={`${fmtDate(b.blockedDate)}${b.reason ? ' - ' + b.reason : ''}`} onDelete={async () => { await api.unblockDate(d.id, b.id); refresh(); }} />
          ))}
          {!avail.data?.blockedDates.length && <Typography color="text.secondary">No blocked dates.</Typography>}
        </Stack>
      </CardContent></Card>

      <FormDialog open={edit} title="Edit doctor profile" fields={fields} onClose={() => setEdit(false)}
        initial={d as unknown as Record<string, unknown>}
        onSubmit={async (v) => { await api.updateMyDoctor(v); refresh(); toast.success('Profile saved'); }} />
    </Box>
  );
}
