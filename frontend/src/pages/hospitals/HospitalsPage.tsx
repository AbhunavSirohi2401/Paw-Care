import { Box, Button, Card, CardContent, FormControlLabel, Switch, TextField } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { api } from '../../services/api';
import PageHeader from '../../components/common/PageHeader';
import EmptyState from '../../components/common/EmptyState';
import { Loading } from '../../components/common/Loading';
import OrgCard from './OrgCard';

export default function HospitalsPage() {
  const [f, setF] = useState({ q: '', city: '', emergency: false });
  const [applied, setApplied] = useState(f);
  const orgs = useQuery({ queryKey: ['orgs', 'HOSPITAL', applied], queryFn: () => api.orgs({ type: 'HOSPITAL', ...applied }) });
  return (
    <Box>
      <PageHeader title="Hospitals & clinics" subtitle="Verified veterinary hospitals. Turn on 'Emergency only' to find 24x7 care fast." />
      <Card sx={{ mb: 2 }}>
        <CardContent component="form" onSubmit={(e) => { e.preventDefault(); setApplied(f); }}
          sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '2fr 1fr auto auto' }, gap: 1.5, alignItems: 'center' }}>
          <TextField label="Search hospitals" value={f.q} onChange={(e) => setF({ ...f, q: e.target.value })} />
          <TextField label="City" value={f.city} onChange={(e) => setF({ ...f, city: e.target.value })} />
          <FormControlLabel control={<Switch checked={f.emergency} onChange={(e) => { const n = { ...f, emergency: e.target.checked }; setF(n); setApplied(n); }} />} label="Emergency only" />
          <Button type="submit" variant="contained">Search</Button>
        </CardContent>
      </Card>
      {orgs.isLoading ? <Loading /> : !orgs.data?.content.length ? <EmptyState title="No hospitals found" /> : (
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 2 }}>
          {orgs.data.content.map((o) => <OrgCard key={o.id} o={o} />)}
        </Box>
      )}
    </Box>
  );
}
