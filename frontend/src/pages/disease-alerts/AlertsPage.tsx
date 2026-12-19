import { Alert, Box, Button, Card, CardContent, Stack, TextField, ToggleButton, ToggleButtonGroup, Typography } from '@mui/material';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import { toast } from '../../store/toast';
import PageHeader from '../../components/common/PageHeader';
import StatusChip from '../../components/common/StatusChip';
import EmptyState from '../../components/common/EmptyState';
import { Loading } from '../../components/common/Loading';
import FormDialog from '../../components/forms/FormDialog';
import { ANIMAL_TYPES, fmtDate, isoDay, label } from '../../utils/format';
import AlertCard from './AlertCard';
import NewsFeed from './NewsFeed';

export default function AlertsPage() {
  const qc = useQueryClient();
  const navigate = useNavigate();
  const { user, hasRole } = useAuth();
  const [view, setView] = useState('active');
  const [state, setState] = useState('');
  const [report, setReport] = useState(false);
  const alerts = useQuery({ queryKey: ['alerts', view, state], queryFn: () => api.alerts(view, state) });
  const mine = useQuery({ queryKey: ['disease-reports', 'mine'], queryFn: () => api.diseaseReports(), enabled: !!user });

  return (
    <Box>
      <PageHeader title="Animal health alerts & disease awareness"
        subtitle="Alerts are published only after review. Suspected concerns are always labelled separately from confirmed outbreaks."
        actions={<>
          {hasRole('DISEASE_MANAGER') && <Button component={Link} to="/disease-alerts/manage">Alert desk</Button>}
          <Button variant="contained" color="warning" onClick={() => (user ? setReport(true) : navigate('/login?next=/disease-alerts'))}>Report a suspected disease</Button>
        </>} />
      <Box sx={{ display: 'flex', gap: 2, flexWrap: 'wrap', mb: 2 }}>
        <ToggleButtonGroup exclusive size="small" color="primary" value={view} onChange={(_, v) => v && setView(v)}>
          <ToggleButton value="active">Active alerts</ToggleButton><ToggleButton value="historical">Historical</ToggleButton><ToggleButton value="all">All</ToggleButton>
        </ToggleButtonGroup>
        <TextField label="Filter by state" value={state} onChange={(e) => setState(e.target.value)} sx={{ maxWidth: 240 }} />
      </Box>
      {alerts.isLoading ? <Loading /> : !alerts.data?.length ? <EmptyState title="No alerts for this view" description="Good news - nothing reported here." /> : (
        <Stack spacing={2}>{alerts.data.map((a) => <AlertCard key={a.id} a={a} />)}</Stack>
      )}
      <NewsFeed state={state} />
      <Alert severity="info" sx={{ mt: 3 }}>
        For official information consult the Department of Animal Husbandry & Dairying, your State Animal Husbandry Department, or the World Organisation for Animal Health (WOAH). PawCare alerts are informational and not a substitute for veterinary advice.
      </Alert>
      {!!mine.data?.length && (
        <Card sx={{ mt: 3 }}><CardContent>
          <Typography variant="h6" sx={{ mb: 1 }}>My reports</Typography>
          {mine.data.map((r) => (
            <Box key={r.id} sx={{ display: 'flex', justifyContent: 'space-between', py: 1, borderBottom: '1px solid #f1f5f9', gap: 1 }}>
              <Typography>{label(r.animalType)} - {r.suspectedDisease ?? 'Unknown illness'} - {r.city} ({fmtDate(r.dateObserved)})</Typography>
              <StatusChip status={r.status} />
            </Box>
          ))}
        </CardContent></Card>
      )}
      <FormDialog open={report} title="Report a suspected animal disease" onClose={() => setReport(false)} submitText="Submit report"
        intro="Your report goes to the PawCare disease desk for veterinary review. It is NOT published automatically."
        initial={{ animalType: 'DOG', city: user?.city, state: user?.state, affectedCount: 1, dateObserved: isoDay() }}
        fields={[
          { name: 'animalType', label: 'Animal', type: 'select', required: true, options: ANIMAL_TYPES },
          { name: 'suspectedDisease', label: 'Suspected disease (optional)' },
          { name: 'symptoms', label: 'Symptoms observed', type: 'textarea', required: true },
          { name: 'location', label: 'Location / area', full: true },
          { name: 'city', label: 'City', required: true },
          { name: 'state', label: 'State', required: true },
          { name: 'affectedCount', label: 'Animals affected', type: 'number', required: true, min: 1 },
          { name: 'dateObserved', label: 'Date observed', type: 'date', required: true },
          { name: 'supportingInfo', label: 'Supporting information (vet diagnosis, lab results, links)', type: 'textarea' },
        ]}
        onSubmit={async (v) => { await api.reportDisease(v); toast.success('Report submitted for review. Thank you.'); qc.invalidateQueries({ queryKey: ['disease-reports'] }); }} />
    </Box>
  );
}
