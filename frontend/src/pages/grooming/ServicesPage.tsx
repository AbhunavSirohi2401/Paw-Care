import { Box, Button, Card, CardContent, Chip, MenuItem, TextField, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../../services/api';
import PageHeader from '../../components/common/PageHeader';
import EmptyState from '../../components/common/EmptyState';
import { Loading } from '../../components/common/Loading';
import { inr, label } from '../../utils/format';

const CATS = ['GROOMING', 'BATHING', 'TRAINING', 'BOARDING', 'WALKING', 'SITTING', 'TRANSPORT'];

export default function ServicesPage() {
  const [category, setCategory] = useState('');
  const [city, setCity] = useState('');
  const list = useQuery({ queryKey: ['provider-services', category, city], queryFn: () => api.providerServices({ category, city }) });
  return (
    <Box>
      <PageHeader title="Grooming, boarding & training" subtitle="Verified service providers near you." />
      <Card sx={{ mb: 2 }}><CardContent sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 1.5 }}>
        <TextField select label="Service" value={category} onChange={(e) => setCategory(e.target.value)}>
          <MenuItem value="">All services</MenuItem>
          {CATS.map((c) => <MenuItem key={c} value={c}>{label(c)}</MenuItem>)}
        </TextField>
        <TextField label="City" value={city} onChange={(e) => setCity(e.target.value)} />
      </CardContent></Card>
      {list.isLoading ? <Loading /> : !list.data?.length ? <EmptyState title="No services found" /> : (
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', lg: 'repeat(3, 1fr)' }, gap: 2 }}>
          {list.data.map(({ service: s, providerName, city: c, phone }) => (
            <Card key={s.id}><CardContent>
              <Chip size="small" label={label(s.category)} sx={{ mb: 1 }} />
              <Typography fontWeight={600}>{s.name}</Typography>
              <Typography variant="body2" color="text.secondary">{providerName} - {c} {s.durationMinutes ? `- ${s.durationMinutes} min` : ''}</Typography>
              <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mt: 1 }}>
                <Typography variant="h6">{inr(s.price)}</Typography>
                <Box>
                  <Button size="small" component={Link} to={`/organizations/${s.organizationId}`}>Details</Button>
                  {phone && <Button size="small" variant="contained" href={`tel:${phone}`}>Call</Button>}
                </Box>
              </Box>
            </CardContent></Card>
          ))}
        </Box>
      )}
    </Box>
  );
}
