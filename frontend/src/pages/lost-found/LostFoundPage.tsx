import { Alert, Box, Button, Card, CardContent, Chip, MenuItem, Stack, Tab, Tabs, TextField, Typography } from '@mui/material';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import { toast } from '../../store/toast';
import PageHeader from '../../components/common/PageHeader';
import PetAvatar from '../../components/common/PetAvatar';
import EmptyState from '../../components/common/EmptyState';
import { Loading } from '../../components/common/Loading';
import FormDialog from '../../components/forms/FormDialog';
import { ANIMAL_TYPES, fmtDate, isoDay, label, timeAgo } from '../../utils/format';

export default function LostFoundPage() {
  const qc = useQueryClient();
  const navigate = useNavigate();
  const user = useAuth((s) => s.user);
  const [tab, setTab] = useState(0);
  const [city, setCity] = useState('');
  const [animalType, setAnimalType] = useState('');
  const [open, setOpen] = useState(false);
  const [matches, setMatches] = useState(0);
  const postType = ['', 'LOST', 'FOUND'][tab];
  const list = useQuery({ queryKey: ['lost-found', postType, city, animalType], queryFn: () => api.lostFound({ postType, city, animalType }) });

  return (
    <Box>
      <PageHeader title="Lost & found pets" subtitle="Report a missing pet or an animal you found. People nearby with matching reports are notified."
        actions={<Button variant="contained" onClick={() => (user ? setOpen(true) : navigate('/login?next=/lost-found'))}>Report lost / found</Button>} />
      {matches > 0 && <Alert severity="success" sx={{ mb: 2 }} onClose={() => setMatches(0)}>We found {matches} possible match(es) nearby and notified their posters.</Alert>}
      <Box sx={{ display: 'flex', gap: 2, flexWrap: 'wrap', alignItems: 'center', mb: 2 }}>
        <Tabs value={tab} onChange={(_, v) => setTab(v)}><Tab label="All" /><Tab label="Lost" /><Tab label="Found" /></Tabs>
        <TextField label="City" value={city} onChange={(e) => setCity(e.target.value)} sx={{ maxWidth: 200 }} />
        <TextField select label="Animal" value={animalType} onChange={(e) => setAnimalType(e.target.value)} sx={{ maxWidth: 160 }}>
          <MenuItem value="">Any</MenuItem>{ANIMAL_TYPES.map((t) => <MenuItem key={t} value={t}>{label(t)}</MenuItem>)}
        </TextField>
      </Box>
      {list.isLoading ? <Loading /> : !list.data?.length ? <EmptyState title="No open reports" /> : (
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 2 }}>
          {list.data.map((p) => (
            <Card key={p.id}><CardContent>
              <Box sx={{ display: 'flex', gap: 2 }}>
                <PetAvatar type={p.animalType} size={52} />
                <Box sx={{ flexGrow: 1 }}>
                  <Stack direction="row" spacing={1} alignItems="center">
                    <Chip size="small" color={p.postType === 'LOST' ? 'error' : 'success'} label={p.postType} />
                    <Typography fontWeight={600}>{p.petName ?? label(p.animalType)}</Typography>
                  </Stack>
                  <Typography sx={{ mt: 1 }}>{p.description}</Typography>
                  <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>Last seen: {p.lastSeenLocation}, {p.city} on {fmtDate(p.seenAt)} - posted {timeAgo(p.createdAt)} by {p.userName}</Typography>
                  <Stack direction="row" spacing={1} sx={{ mt: 1 }}>
                    {p.contactPhone && <Button size="small" variant="contained" href={`tel:${p.contactPhone}`}>Call {p.contactPhone}</Button>}
                    {user?.id === p.userId && <Button size="small" onClick={async () => { await api.resolveLostFound(p.id); toast.success('Marked as resolved'); qc.invalidateQueries({ queryKey: ['lost-found'] }); }}>Mark resolved</Button>}
                  </Stack>
                </Box>
              </Box>
            </CardContent></Card>
          ))}
        </Box>
      )}
      <FormDialog open={open} title="Report a lost or found animal" onClose={() => setOpen(false)}
        initial={{ postType: 'LOST', animalType: 'DOG', city: user?.city, contactPhone: user?.phone, seenAt: isoDay() }}
        fields={[
          { name: 'postType', label: 'I have', type: 'select', required: true, options: [{ value: 'LOST', label: 'Lost my pet' }, { value: 'FOUND', label: 'Found an animal' }] },
          { name: 'animalType', label: 'Animal', type: 'select', required: true, options: ANIMAL_TYPES },
          { name: 'petName', label: 'Pet name (if known)' },
          { name: 'seenAt', label: 'Date last seen', type: 'date' },
          { name: 'description', label: 'Description (colour, collar, marks)', type: 'textarea', required: true },
          { name: 'lastSeenLocation', label: 'Location', required: true },
          { name: 'city', label: 'City', required: true },
          { name: 'contactPhone', label: 'Contact phone', type: 'tel', required: true },
        ]}
        onSubmit={async (v) => { const r = await api.createLostFound(v); setMatches(r.possibleMatches.length); toast.success('Report posted'); qc.invalidateQueries({ queryKey: ['lost-found'] }); }} />
    </Box>
  );
}
