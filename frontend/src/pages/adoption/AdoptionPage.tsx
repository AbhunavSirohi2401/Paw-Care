import {
  Alert, Box, Button, Card, CardActionArea, CardContent, Chip, Dialog, DialogActions, DialogContent, DialogTitle, MenuItem,
  Stack, TextField, ToggleButton, ToggleButtonGroup, Typography,
} from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import { toast } from '../../store/toast';
import PageHeader from '../../components/common/PageHeader';
import PetAvatar from '../../components/common/PetAvatar';
import StatusChip from '../../components/common/StatusChip';
import EmptyState from '../../components/common/EmptyState';
import { Loading } from '../../components/common/Loading';
import FormDialog from '../../components/forms/FormDialog';
import { age, label } from '../../utils/format';

export default function AdoptionPage() {
  const [params, setParams] = useSearchParams();
  const navigate = useNavigate();
  const user = useAuth((s) => s.user);
  const [kind, setKind] = useState('');
  const [animalType, setAnimalType] = useState('');
  const [city, setCity] = useState('');
  const [apply, setApply] = useState(false);
  const list = useQuery({ queryKey: ['adoption', kind, animalType, city], queryFn: () => api.adoptionListings({ kind, animalType, city }) });
  const openId = params.get('open');
  const open = list.data?.find((l) => l.id === openId);

  return (
    <Box>
      <PageHeader title="Adopt & foster" subtitle="Animals cared for by verified rescue organizations. Adoption is free; organizations may screen applicants."
        actions={user && <Button component={Link} to="/adoption/applications">My applications</Button>} />
      <Card sx={{ mb: 2 }}><CardContent sx={{ display: 'flex', gap: 1.5, flexWrap: 'wrap', alignItems: 'center' }}>
        <ToggleButtonGroup exclusive size="small" value={kind} onChange={(_, v) => setKind(v ?? '')} color="primary">
          <ToggleButton value="">All</ToggleButton><ToggleButton value="ADOPTION">Adopt</ToggleButton><ToggleButton value="FOSTER">Foster</ToggleButton>
        </ToggleButtonGroup>
        <TextField select label="Animal" value={animalType} onChange={(e) => setAnimalType(e.target.value)} sx={{ maxWidth: 180 }}>
          <MenuItem value="">Any</MenuItem>{['DOG', 'CAT', 'BIRD', 'RABBIT'].map((t) => <MenuItem key={t} value={t}>{label(t)}</MenuItem>)}
        </TextField>
        <TextField label="City" value={city} onChange={(e) => setCity(e.target.value)} sx={{ maxWidth: 220 }} />
      </CardContent></Card>
      {list.isLoading ? <Loading rows={6} /> : !list.data?.length ? <EmptyState title="No animals listed right now" /> : (
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', lg: 'repeat(3, 1fr)' }, gap: 2 }}>
          {list.data.map((a) => (
            <Card key={a.id}><CardActionArea onClick={() => setParams({ open: a.id })} sx={{ height: '100%' }}><CardContent>
              <Box sx={{ display: 'flex', gap: 2, alignItems: 'center' }}>
                <PetAvatar type={a.animalType} size={56} />
                <Box sx={{ flexGrow: 1 }}>
                  <Typography variant="h6">{a.name}</Typography>
                  <Typography color="text.secondary">{a.breed} - {label(a.gender)} - {age(undefined, a.ageMonths)}</Typography>
                </Box>
              </Box>
              <Typography variant="body2" sx={{ mt: 1.5 }} color="text.secondary">{a.rescueBackground}</Typography>
              <Stack direction="row" spacing={1} sx={{ mt: 1.5 }}>
                <Chip size="small" label={a.kind === 'FOSTER' ? 'Needs foster' : 'For adoption'} color={a.kind === 'FOSTER' ? 'secondary' : 'primary'} />
                <StatusChip status={a.status} />
                <Chip size="small" variant="outlined" label={a.city} />
              </Stack>
            </CardContent></CardActionArea></Card>
          ))}
        </Box>
      )}
      <Dialog open={!!open} onClose={() => setParams({})} fullWidth maxWidth="sm">
        {open && <>
          <DialogTitle>{open.name} <Typography component="span" color="text.secondary">- {open.organizationName}</Typography></DialogTitle>
          <DialogContent dividers>
            <Stack spacing={1}>
              <Typography><b>Animal:</b> {label(open.animalType)}, {open.breed}, {label(open.gender)}, {age(undefined, open.ageMonths)}</Typography>
              <Typography><b>Health:</b> {open.healthStatus}</Typography>
              <Typography><b>Vaccination:</b> {open.vaccinationDetails}</Typography>
              <Typography><b>Story:</b> {open.rescueBackground}</Typography>
              <Typography><b>Requirements:</b> {open.requirements}</Typography>
            </Stack>
            {open.status !== 'AVAILABLE' && <Alert severity="info" sx={{ mt: 2 }}>{open.name} is currently reserved.</Alert>}
          </DialogContent>
          <DialogActions>
            <Button onClick={() => setParams({})}>Close</Button>
            <Button variant="contained" disabled={open.status !== 'AVAILABLE'}
              onClick={() => (user ? setApply(true) : navigate(`/login?next=/adoption?open=${open.id}`))}>
              {open.kind === 'FOSTER' ? 'Apply to foster' : 'Apply to adopt'}
            </Button>
          </DialogActions>
        </>}
      </Dialog>
      <FormDialog open={apply} title={`Application for ${open?.name ?? ''}`} submitText="Submit application" onClose={() => setApply(false)}
        initial={{ phone: user?.phone, homeType: 'APARTMENT' }}
        fields={[
          { name: 'message', label: 'Tell the shelter about yourself and your home', type: 'textarea', required: true },
          { name: 'homeType', label: 'Home type', type: 'select', options: ['APARTMENT', 'INDEPENDENT_HOUSE', 'FARM', 'OTHER'] },
          { name: 'phone', label: 'Phone', type: 'tel', required: true },
          { name: 'hasOtherPets', label: 'I have other pets at home', type: 'checkbox' },
        ]}
        onSubmit={async (v) => { await api.applyAdoption({ ...v, listingId: open!.id, hasOtherPets: !!v.hasOtherPets }); toast.success('Application sent'); setParams({}); }} />
    </Box>
  );
}
