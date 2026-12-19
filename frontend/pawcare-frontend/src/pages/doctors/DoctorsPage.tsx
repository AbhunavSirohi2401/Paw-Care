import { Avatar, Box, Button, Card, CardActions, CardContent, Chip, MenuItem, Stack, TextField, Typography } from '@mui/material';
import Star from '@mui/icons-material/Star';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../../services/api';
import PageHeader from '../../components/common/PageHeader';
import EmptyState from '../../components/common/EmptyState';
import ErrorAlert from '../../components/common/ErrorAlert';
import { Loading } from '../../components/common/Loading';
import { CONSULT_TYPES, inr, label } from '../../utils/format';

export default function DoctorsPage() {
  const [params] = useSearchParams();
  const [f, setF] = useState({ q: '', city: '', consultationType: '', language: '' });
  const [applied, setApplied] = useState(f);
  const docs = useQuery({ queryKey: ['doctors', applied], queryFn: () => api.doctors(applied) });
  const pet = params.get('pet');

  return (
    <Box>
      <PageHeader title="Find a veterinarian" subtitle="All doctors listed are verified by PawCare. Book in-clinic, home-visit or online consultations." />
      <Card sx={{ mb: 2 }}>
        <CardContent component="form" onSubmit={(e) => { e.preventDefault(); setApplied(f); }}
          sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', md: '2fr 1fr 1fr 1fr auto' }, gap: 1.5 }}>
          <TextField label="Search name or specialization" value={f.q} onChange={(e) => setF({ ...f, q: e.target.value })} />
          <TextField label="City" value={f.city} onChange={(e) => setF({ ...f, city: e.target.value })} />
          <TextField select label="Consultation" value={f.consultationType} onChange={(e) => setF({ ...f, consultationType: e.target.value })}>
            <MenuItem value="">Any</MenuItem>
            {CONSULT_TYPES.map((t) => <MenuItem key={t} value={t}>{label(t)}</MenuItem>)}
          </TextField>
          <TextField label="Language" value={f.language} onChange={(e) => setF({ ...f, language: e.target.value })} />
          <Button type="submit" variant="contained">Search</Button>
        </CardContent>
      </Card>
      <ErrorAlert error={docs.error} />
      {docs.isLoading ? <Loading rows={6} /> : !docs.data?.content.length ? <EmptyState title="No doctors match" description="Try a different city or clear filters." /> : (
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 2 }}>
          {docs.data.content.map(({ doctor: d, hospitalName }) => (
            <Card key={d.id} sx={{ display: 'flex', flexDirection: 'column' }}>
              <CardContent sx={{ display: 'flex', gap: 2, flexGrow: 1 }}>
                <Avatar sx={{ width: 56, height: 56, bgcolor: 'primary.light', fontWeight: 700 }}>{d.fullName.split(' ').map((x) => x[0]).slice(0, 2).join('')}</Avatar>
                <Box sx={{ minWidth: 0, flexGrow: 1 }}>
                  <Box sx={{ display: 'flex', justifyContent: 'space-between', gap: 1 }}>
                    <Typography variant="h6">Dr. {d.fullName}</Typography>
                    <Chip size="small" icon={<Star sx={{ fontSize: 16 }} />} label={`${Number(d.rating).toFixed(1)} (${d.ratingCount})`} color="success" variant="outlined" />
                  </Box>
                  <Typography color="text.secondary">{d.specialization} - {d.experienceYears} yrs exp.</Typography>
                  <Typography variant="body2" color="text.secondary">{d.qualification}</Typography>
                  <Typography variant="body2" sx={{ mt: 0.5 }}>{hospitalName ? `${hospitalName}, ` : ''}{d.city}</Typography>
                  <Stack direction="row" spacing={0.5} sx={{ mt: 1, flexWrap: 'wrap', gap: 0.5 }}>
                    {d.consultationTypes.map((t) => <Chip key={t} size="small" label={label(t)} />)}
                    {d.languages.slice(0, 3).map((l) => <Chip key={l} size="small" variant="outlined" label={l} />)}
                  </Stack>
                </Box>
              </CardContent>
              <CardActions sx={{ justifyContent: 'space-between', px: 2, pb: 2 }}>
                <Typography fontWeight={600}>{inr(d.clinicFee)} <Typography component="span" variant="body2" color="text.secondary">per visit</Typography></Typography>
                <Button component={Link} to={`/doctors/${d.id}${pet ? `?pet=${pet}` : ''}`} variant="contained">Book appointment</Button>
              </CardActions>
            </Card>
          ))}
        </Box>
      )}
    </Box>
  );
}
