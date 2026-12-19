import { Alert, AlertTitle, Box, Button, Chip, Stack, Typography } from '@mui/material';
import { Link } from 'react-router-dom';
import type { DiseaseAlert } from '../../types';
import { fmtDate, label } from '../../utils/format';

export const STATUS_TEXT: Record<string, string> = {
  SUSPECTED: 'Suspected - not confirmed. Under expert review.',
  VERIFIED: 'Verified by a PawCare veterinary reviewer.',
  CONFIRMED: 'Confirmed by an authoritative source.',
  RESOLVED: 'Resolved - no longer active.',
};

export default function AlertCard({ a, compact }: { a: DiseaseAlert; compact?: boolean }) {
  const severity = a.status === 'RESOLVED' ? 'success' : a.status === 'SUSPECTED' ? 'warning' : a.severity === 'HIGH' ? 'error' : 'warning';
  return (
    <Alert severity={severity} variant="outlined" sx={{ bgcolor: '#fff', '& .MuiAlert-message': { width: '100%' } }}>
      <AlertTitle sx={{ display: 'flex', gap: 1, flexWrap: 'wrap', alignItems: 'center' }}>
        <b>{a.diseaseName}</b>
        <Chip size="small" label={label(a.status)} color={a.status === 'CONFIRMED' ? 'error' : a.status === 'SUSPECTED' ? 'warning' : a.status === 'RESOLVED' ? 'success' : 'info'} />
        <Chip size="small" variant="outlined" label={`${label(a.severity)} severity`} />
        {a.species.map((s) => <Chip key={s} size="small" variant="outlined" label={label(s)} />)}
      </AlertTitle>
      <Typography fontWeight={600}>{a.title}</Typography>
      <Typography variant="body2" color="text.secondary">{a.regionLabel ?? [a.city, a.state].filter(Boolean).join(', ')} - last updated {fmtDate(a.updatedAt)}</Typography>
      <Typography variant="body2" sx={{ mt: 0.5, fontStyle: 'italic' }}>{STATUS_TEXT[a.status]}</Typography>
      {!compact && a.recommendedActions && <Typography variant="body2" sx={{ mt: 1 }}><b>What to do:</b> {a.recommendedActions}</Typography>}
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mt: 1, gap: 1, flexWrap: 'wrap' }}>
        <Stack direction="row" spacing={0.5} sx={{ flexWrap: 'wrap' }}>
          {a.sources.slice(0, 2).map((s) => <Typography key={s} variant="caption" color="text.secondary">Source: {s}</Typography>)}
        </Stack>
        <Button size="small" component={Link} to={`/disease-alerts/${a.id}`}>Details</Button>
      </Box>
    </Alert>
  );
}
