import { Alert, Box, Button, Card, CardContent, Chip, MenuItem, Stack, TextField, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import { toast } from '../../store/toast';
import type { DiagnosticTest } from '../../types';
import PageHeader from '../../components/common/PageHeader';
import EmptyState from '../../components/common/EmptyState';
import { Loading } from '../../components/common/Loading';
import FormDialog from '../../components/forms/FormDialog';
import { inr, label } from '../../utils/format';

export default function LabsPage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const user = useAuth((s) => s.user);
  const [city, setCity] = useState('');
  const [labId, setLabId] = useState(params.get('lab') ?? '');
  const [book, setBook] = useState<DiagnosticTest | null>(null);
  const labs = useQuery({ queryKey: ['orgs', 'LABORATORY', city], queryFn: () => api.orgs({ type: 'LABORATORY', city }) });
  useEffect(() => { if (!labId && labs.data?.content.length) setLabId(labs.data.content[0].id); }, [labs.data, labId]);
  const tests = useQuery({ queryKey: ['lab-tests', labId], queryFn: () => api.labTests(labId), enabled: !!labId });
  const pets = useQuery({ queryKey: ['pets'], queryFn: api.pets, enabled: !!user });
  const lab = labs.data?.content.find((l) => l.id === labId);

  return (
    <Box>
      <PageHeader title="Labs & diagnostics" subtitle="Blood tests, X-rays, ultrasound and more. Reports land directly in your pet's health record."
        actions={user && <Button component={Link} to="/labs/bookings">My lab bookings</Button>} />
      <Card sx={{ mb: 2 }}><CardContent sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 2fr' }, gap: 1.5 }}>
        <TextField label="City" value={city} onChange={(e) => { setCity(e.target.value); setLabId(''); }} />
        <TextField select label="Laboratory" value={labId} onChange={(e) => setLabId(e.target.value)}>
          {labs.data?.content.map((l) => <MenuItem key={l.id} value={l.id}>{l.name} - {l.city}</MenuItem>)}
        </TextField>
      </CardContent></Card>
      {lab && (
        <Alert severity="info" sx={{ mb: 2 }}>
          <b>{lab.name}</b> - {lab.address} - {lab.openingHours} {lab.homeService && '- Home sample collection available'}
        </Alert>
      )}
      {tests.isLoading ? <Loading /> : !tests.data?.length ? <EmptyState title="Select a laboratory to see its tests" /> : (
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', lg: 'repeat(3, 1fr)' }, gap: 2 }}>
          {tests.data.map((t) => (
            <Card key={t.id}><CardContent>
              <Typography fontWeight={600}>{t.name}</Typography>
              <Typography variant="body2" color="text.secondary">{label(t.category)}{t.sampleType ? ` - ${t.sampleType} sample` : ''} - results in ~{t.turnaroundHours}h</Typography>
              <Stack direction="row" sx={{ mt: 1, justifyContent: 'space-between', alignItems: 'center' }}>
                <Typography variant="h6">{inr(t.price)}</Typography>
                {t.homeCollection && <Chip size="small" color="info" label="Home collection" />}
              </Stack>
              <Button fullWidth variant="contained" sx={{ mt: 1.5 }}
                onClick={() => (user ? setBook(t) : navigate(`/login?next=/labs?lab=${labId}`))}>Book test</Button>
            </CardContent></Card>
          ))}
        </Box>
      )}
      <FormDialog open={!!book} title={`Book: ${book?.name}`} submitText="Confirm booking" onClose={() => setBook(null)}
        initial={{ petId: pets.data?.[0]?.id }}
        intro={!pets.data?.length ? 'Add a pet first from My Pets.' : undefined}
        fields={[
          { name: 'petId', label: 'Pet', type: 'select', required: true, options: (pets.data ?? []).map((p) => ({ value: p.id, label: p.name })) },
          { name: 'scheduledAt', label: 'Date & time', type: 'datetime', required: true },
          ...(book?.homeCollection ? [{ name: 'homeCollection', label: 'Home sample collection', type: 'checkbox' as const },
            { name: 'address', label: 'Collection address', full: true }] : []),
        ]}
        onSubmit={async (v) => { await api.bookLab({ ...v, testId: book!.id, homeCollection: !!v.homeCollection }); toast.success('Lab test booked'); navigate('/labs/bookings'); }} />
    </Box>
  );
}
