import { Alert, Box, Card, CardContent, Chip, Stack, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { useParams } from 'react-router-dom';
import { api } from '../../services/api';
import ErrorAlert from '../../components/common/ErrorAlert';
import { PageLoader } from '../../components/common/Loading';
import { fmtDate, fmtDateTime, label } from '../../utils/format';
import { STATUS_TEXT } from './AlertCard';

export default function AlertDetailPage() {
  const { id = '' } = useParams();
  const q = useQuery({ queryKey: ['alert', id], queryFn: () => api.alert(id) });
  if (q.isLoading) return <PageLoader />;
  const a = q.data;
  if (!a) return <ErrorAlert error={q.error ?? 'Alert not found'} />;
  const rows: [string, string | undefined][] = [
    ['Symptoms', a.symptoms], ['Transmission', a.transmission], ['Preventive measures', a.preventiveMeasures],
    ['Vaccination', a.vaccinationInfo], ['Recommended actions for pet owners', a.recommendedActions],
  ];
  return (
    <Box>
      <Stack direction="row" spacing={1} sx={{ mb: 1, flexWrap: 'wrap' }}>
        <Chip label={label(a.status)} color={a.status === 'CONFIRMED' ? 'error' : a.status === 'SUSPECTED' ? 'warning' : 'success'} />
        <Chip variant="outlined" label={`${label(a.severity)} severity`} />
        {a.species.map((s) => <Chip key={s} variant="outlined" label={label(s)} />)}
      </Stack>
      <Typography variant="h5">{a.title}</Typography>
      <Typography color="text.secondary">{a.diseaseName} - {a.regionLabel ?? [a.city, a.state].filter(Boolean).join(', ')}</Typography>
      <Alert severity={a.status === 'SUSPECTED' ? 'warning' : 'info'} sx={{ my: 2 }}>
        <b>Verification status:</b> {STATUS_TEXT[a.status]} Published {fmtDateTime(a.publishedAt)}; last updated {fmtDate(a.updatedAt)}.
      </Alert>
      <Card><CardContent>
        {rows.filter(([, v]) => v).map(([k, v]) => (
          <Box key={k} sx={{ mb: 2 }}><Typography variant="subtitle2" color="primary">{k}</Typography><Typography>{v}</Typography></Box>
        ))}
        <Typography variant="subtitle2" color="primary">Sources</Typography>
        {a.sources.length ? a.sources.map((s) => <Typography key={s}>- {s}</Typography>) : <Typography color="text.secondary">Under review - no authoritative source yet.</Typography>}
      </CardContent></Card>
    </Box>
  );
}
