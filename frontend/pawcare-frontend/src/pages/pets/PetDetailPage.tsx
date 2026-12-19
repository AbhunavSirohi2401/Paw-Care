import {
  Box, Button, Card, CardContent, Chip, IconButton, List, ListItem, ListItemText, Stack, Tab, Tabs, Typography,
} from '@mui/material';
import Edit from '@mui/icons-material/Edit';
import DeleteOutline from '@mui/icons-material/DeleteOutline';
import CheckCircleOutline from '@mui/icons-material/CheckCircleOutline';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api } from '../../services/api';
import PageHeader from '../../components/common/PageHeader';
import PetAvatar from '../../components/common/PetAvatar';
import StatusChip from '../../components/common/StatusChip';
import EmptyState from '../../components/common/EmptyState';
import ErrorAlert from '../../components/common/ErrorAlert';
import { PageLoader } from '../../components/common/Loading';
import ConfirmDialog from '../../components/common/ConfirmDialog';
import FormDialog from '../../components/forms/FormDialog';
import { toast } from '../../store/toast';
import { useAuth } from '../../store/auth';
import { age, fmtDate, isoDay, label } from '../../utils/format';
import { PET_FIELDS } from './petFields';

const KIND_COLOR: Record<string, string> = {
  CONSULTATION: '#0f766e', VACCINATION: '#16a34a', BOOSTER: '#16a34a', LAB_REPORT: '#6366f1', LAB_TEST: '#6366f1',
  PRESCRIPTION: '#d97706', APPOINTMENT: '#2563eb', SURGERY: '#dc2626', DEWORMING: '#65a30d', WEIGHT: '#64748b',
};

export default function PetDetailPage() {
  const { id = '' } = useParams();
  const qc = useQueryClient();
  const navigate = useNavigate();
  const me = useAuth((s) => s.user);
  const [tab, setTab] = useState(0);
  const [dialog, setDialog] = useState<'' | 'edit' | 'record' | 'reminder' | 'delete'>('');

  const pet = useQuery({ queryKey: ['pet', id], queryFn: () => api.pet(id) });
  const timeline = useQuery({ queryKey: ['timeline', id], queryFn: () => api.timeline(id) });
  const records = useQuery({ queryKey: ['records', id], queryFn: () => api.records(id) });
  const rx = useQuery({ queryKey: ['rx', id], queryFn: () => api.prescriptions(id) });
  const rem = useQuery({ queryKey: ['reminders', id], queryFn: () => api.reminders(id) });
  const refresh = () => ['pet', 'timeline', 'records', 'rx', 'reminders'].forEach((k) => qc.invalidateQueries({ queryKey: [k, id] }));
  const remStatus = useMutation({ mutationFn: (v: { id: string; s: string }) => api.setReminderStatus(v.id, v.s), onSuccess: refresh });

  if (pet.isLoading) return <PageLoader />;
  if (pet.error || !pet.data) return <ErrorAlert error={pet.error ?? 'Pet not found'} />;
  const p = pet.data;
  const isOwner = me?.id === p.ownerId;

  return (
    <Box>
      <PageHeader title={p.name} subtitle={`${p.breed ?? label(p.animalType)} ${p.dateOfBirth ? '- ' + age(p.dateOfBirth) : ''}`}
        actions={isOwner && <>
          <Button component={Link} to={`/doctors?pet=${p.id}`} variant="contained">Book appointment</Button>
          <Button startIcon={<Edit />} onClick={() => setDialog('edit')}>Edit</Button>
          <IconButton color="error" onClick={() => setDialog('delete')} aria-label="Delete pet"><DeleteOutline /></IconButton>
        </>} />
      <Card sx={{ mb: 2 }}>
        <CardContent sx={{ display: 'flex', gap: 3, flexWrap: 'wrap', alignItems: 'center' }}>
          <PetAvatar type={p.animalType} size={72} />
          {[['Type', label(p.animalType)], ['Gender', label(p.gender)], ['Born', fmtDate(p.dateOfBirth)], ['Weight', p.weightKg ? `${p.weightKg} kg` : '-'],
            ['Colour', p.colour ?? '-'], ['Microchip', p.microchipNumber ?? '-']].map(([k, v]) => (
            <Box key={k}><Typography variant="caption" color="text.secondary">{k}</Typography><Typography fontWeight={600}>{v || '-'}</Typography></Box>
          ))}
          <Box sx={{ flexBasis: '100%', display: 'flex', gap: 1, flexWrap: 'wrap' }}>
            {p.allergies && <Chip color="warning" label={`Allergies: ${p.allergies}`} />}
            {p.existingConditions && <Chip color="info" label={`Conditions: ${p.existingConditions}`} />}
            {p.currentMedications && <Chip label={`Medications: ${p.currentMedications}`} />}
          </Box>
        </CardContent>
      </Card>

      <Tabs value={tab} onChange={(_, v) => setTab(v)} variant="scrollable" sx={{ mb: 2, borderBottom: '1px solid #e2e8f0' }}>
        <Tab label="Health timeline" /><Tab label={`Records (${records.data?.length ?? 0})`} />
        <Tab label={`Prescriptions (${rx.data?.length ?? 0})`} /><Tab label={`Reminders (${rem.data?.filter((r) => r.status === 'PENDING').length ?? 0})`} />
      </Tabs>

      {tab === 0 && (
        !timeline.data?.length ? <EmptyState title="No history yet" description="Appointments, records and lab tests will appear here." /> : (
          <Box sx={{ position: 'relative', pl: 3, '&:before': { content: '""', position: 'absolute', left: 9, top: 6, bottom: 6, width: 2, bgcolor: '#e2e8f0' } }}>
            {timeline.data.map((t, i) => (
              <Box key={t.kind + t.refId + i} sx={{ position: 'relative', mb: 2 }}>
                <Box sx={{ position: 'absolute', left: -20, top: 6, width: 12, height: 12, borderRadius: '50%', bgcolor: KIND_COLOR[t.kind] ?? '#94a3b8', border: '2px solid #fff' }} />
                <Card><CardContent sx={{ py: 1.5, '&:last-child': { pb: 1.5 } }}>
                  <Box sx={{ display: 'flex', justifyContent: 'space-between', gap: 1, flexWrap: 'wrap' }}>
                    <Typography fontWeight={600}>{t.title}</Typography>
                    <Stack direction="row" spacing={1}><Chip size="small" label={label(t.kind)} variant="outlined" /><StatusChip status={t.status} /></Stack>
                  </Box>
                  <Typography variant="body2" color="text.secondary">{fmtDate(t.date)} {t.subtitle ? `- ${t.subtitle}` : ''}</Typography>
                </CardContent></Card>
              </Box>
            ))}
          </Box>
        )
      )}

      {tab === 1 && (
        <Box>
          <Button variant="outlined" sx={{ mb: 2 }} onClick={() => setDialog('record')}>Add record</Button>
          {!records.data?.length ? <EmptyState title="No medical records" /> : (
            <Stack spacing={1.5}>{records.data.map((r) => (
              <Card key={r.id}><CardContent>
                <Box sx={{ display: 'flex', justifyContent: 'space-between', gap: 1 }}>
                  <Typography fontWeight={600}>{r.title}</Typography><Chip size="small" label={label(r.recordType)} />
                </Box>
                <Typography variant="body2" color="text.secondary">{fmtDate(r.recordDate)} {r.doctorName ? `- Dr. ${r.doctorName}` : '- added by owner'}</Typography>
                {r.description && <Typography sx={{ mt: 1, whiteSpace: 'pre-line' }}>{r.description}</Typography>}
                {r.attachmentUrl && <Button size="small" href={r.attachmentUrl} target="_blank" rel="noopener noreferrer" sx={{ mt: 1, px: 0 }}>Open attachment</Button>}
              </CardContent></Card>
            ))}</Stack>
          )}
        </Box>
      )}

      {tab === 2 && (!rx.data?.length ? <EmptyState title="No prescriptions" description="Prescriptions issued by your vet after a consultation appear here." /> : (
        <Stack spacing={1.5}>{rx.data.map((r) => {
          const valid = r.validUntil >= isoDay();
          return (
            <Card key={r.id}><CardContent>
              <Box sx={{ display: 'flex', justifyContent: 'space-between', gap: 1, flexWrap: 'wrap' }}>
                <Typography fontWeight={600}>Dr. {r.doctorName} - {fmtDate(r.issuedDate)}</Typography>
                <StatusChip status={valid ? 'VALID' : 'EXPIRED'} />
              </Box>
              <Typography variant="body2" color="text.secondary">{r.notes} - valid until {fmtDate(r.validUntil)}</Typography>
              <List dense>{r.items.map((i) => (
                <ListItem key={i.id} disableGutters><ListItemText primary={i.medicineName} secondary={[i.dosage, i.frequency, i.duration].filter(Boolean).join(' - ')} /></ListItem>
              ))}</List>
              {valid && isOwner && <Button component={Link} to={`/pharmacy?rx=${r.id}`} size="small" variant="outlined">Order medicines</Button>}
            </CardContent></Card>
          );
        })}</Stack>
      ))}

      {tab === 3 && (
        <Box>
          <Button variant="outlined" sx={{ mb: 2 }} onClick={() => setDialog('reminder')}>Add reminder</Button>
          {!rem.data?.length ? <EmptyState title="No reminders" description="Your vet can set reminders for vaccines, boosters and follow-ups." /> : (
            <Stack spacing={1}>{rem.data.map((r) => (
              <Card key={r.id}><CardContent sx={{ display: 'flex', alignItems: 'center', gap: 2, py: 1.5, '&:last-child': { pb: 1.5 } }}>
                <Box sx={{ flexGrow: 1 }}>
                  <Typography fontWeight={600}>{r.title}</Typography>
                  <Typography variant="body2" color="text.secondary">{label(r.reminderType)} - due {fmtDate(r.dueDate)} {r.notes ? `- ${r.notes}` : ''}</Typography>
                </Box>
                <StatusChip status={r.status} />
                {isOwner && r.status === 'PENDING' && (
                  <Button size="small" startIcon={<CheckCircleOutline />} onClick={() => remStatus.mutate({ id: r.id, s: 'DONE' })}>Done</Button>
                )}
              </CardContent></Card>
            ))}</Stack>
          )}
        </Box>
      )}

      <FormDialog open={dialog === 'edit'} title={`Edit ${p.name}`} fields={PET_FIELDS} initial={p as unknown as Record<string, unknown>}
        onClose={() => setDialog('')} onSubmit={async (v) => { await api.updatePet(id, v); refresh(); toast.success('Saved'); }} />
      <FormDialog open={dialog === 'record'} title="Add health record" onClose={() => setDialog('')}
        initial={{ recordType: 'VACCINATION', recordDate: isoDay() }}
        fields={[
          { name: 'recordType', label: 'Type', type: 'select', required: true, options: ['VACCINATION', 'CONSULTATION', 'LAB_REPORT', 'SURGERY', 'ALLERGY', 'MEDICATION', 'WEIGHT', 'DOCUMENT', 'NOTE'] },
          { name: 'recordDate', label: 'Date', type: 'date', required: true },
          { name: 'title', label: 'Title', required: true, full: true },
          { name: 'description', label: 'Details', type: 'textarea' },
          { name: 'weightKg', label: 'Weight (kg)', type: 'number' },
          { name: 'attachmentUrl', label: 'Document link (optional)' },
        ]}
        onSubmit={async (v) => { await api.addRecord(id, v); refresh(); toast.success('Record added'); }} />
      <FormDialog open={dialog === 'reminder'} title="Add reminder" onClose={() => setDialog('')} initial={{ reminderType: 'VACCINATION', dueDate: isoDay(30) }}
        intro="Use the schedule your veterinarian prescribed for your pet."
        fields={[
          { name: 'title', label: 'Title', required: true, full: true },
          { name: 'reminderType', label: 'Type', type: 'select', required: true, options: ['VACCINATION', 'BOOSTER', 'DEWORMING', 'CHECKUP', 'FOLLOW_UP', 'MEDICATION'] },
          { name: 'dueDate', label: 'Due date', type: 'date', required: true },
          { name: 'notes', label: 'Notes', type: 'textarea' },
        ]}
        onSubmit={async (v) => { await api.addReminder(id, v); refresh(); toast.success('Reminder added'); }} />
      <ConfirmDialog open={dialog === 'delete'} danger title={`Delete ${p.name}?`} confirmText="Delete"
        message="This permanently removes the pet and all of its health records. This cannot be undone."
        onClose={() => setDialog('')}
        onConfirm={async () => { await api.deletePet(id); qc.invalidateQueries({ queryKey: ['pets'] }); toast.success('Pet deleted'); navigate('/pets'); }} />
    </Box>
  );
}
