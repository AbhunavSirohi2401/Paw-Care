import { Box, Button, Card, CardActionArea, CardContent, Chip, Stack, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { Link, useParams } from 'react-router-dom';
import { api } from '../../services/api';
import ErrorAlert from '../../components/common/ErrorAlert';
import { PageLoader } from '../../components/common/Loading';
import StatusChip from '../../components/common/StatusChip';
import { inr, label } from '../../utils/format';

export default function OrganizationDetailPage() {
  const { id = '' } = useParams();
  const org = useQuery({ queryKey: ['org', id], queryFn: () => api.org(id) });
  const o = org.data;
  const doctors = useQuery({ queryKey: ['org-doctors', id], queryFn: () => api.orgDoctors(id), enabled: o?.type === 'HOSPITAL' });
  const tests = useQuery({ queryKey: ['lab-tests', id], queryFn: () => api.labTests(id), enabled: o?.type === 'LABORATORY' });
  const services = useQuery({ queryKey: ['org-services', id], queryFn: () => api.orgServices(id), enabled: !!o });

  if (org.isLoading) return <PageLoader />;
  if (!o) return <ErrorAlert error={org.error ?? 'Not found'} />;

  return (
    <Box>
      <Card sx={{ mb: 2 }}>
        <CardContent>
          <Box sx={{ display: 'flex', justifyContent: 'space-between', gap: 2, flexWrap: 'wrap' }}>
            <Box>
              <Typography variant="overline" color="primary">{label(o.type)}</Typography>
              <Typography variant="h5">{o.name}</Typography>
              <Typography color="text.secondary">{o.address}, {o.city} {o.state ? `, ${o.state}` : ''}</Typography>
            </Box>
            <Stack spacing={1} alignItems="flex-end">
              <StatusChip status={o.verificationStatus} />
              {o.phone && <Button variant="contained" href={`tel:${o.phone}`}>Call {o.phone}</Button>}
            </Stack>
          </Box>
          <Typography sx={{ mt: 2 }}>{o.description}</Typography>
          <Typography sx={{ mt: 1 }}><b>Hours:</b> {o.openingHours ?? '-'}</Typography>
          <Stack direction="row" sx={{ mt: 1.5, flexWrap: 'wrap', gap: 0.5 }}>
            {o.emergencyServices && <Chip color="error" label="24x7 Emergency" />}
            {o.homeService && <Chip color="info" label="Home service" />}
            {o.facilities.map((f) => <Chip key={f} variant="outlined" label={f} />)}
            {o.animalTypes.map((a) => <Chip key={a} size="small" label={label(a)} />)}
          </Stack>
        </CardContent>
      </Card>

      {o.type === 'HOSPITAL' && (
        <>
          <Typography variant="h6" sx={{ mb: 1 }}>Doctors at {o.name}</Typography>
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 2, mb: 2 }}>
            {doctors.data?.map(({ doctor: d }) => (
              <Card key={d.id}><CardActionArea component={Link} to={`/doctors/${d.id}`}><CardContent>
                <Typography fontWeight={600}>Dr. {d.fullName}</Typography>
                <Typography variant="body2" color="text.secondary">{d.specialization} - {inr(d.clinicFee)}</Typography>
              </CardContent></CardActionArea></Card>
            ))}
            {!doctors.data?.length && <Typography color="text.secondary">No doctors listed yet.</Typography>}
          </Box>
        </>
      )}
      {o.type === 'LABORATORY' && (
        <>
          <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 1 }}>
            <Typography variant="h6">Tests offered</Typography>
            <Button component={Link} to={`/labs?lab=${o.id}`} variant="contained">Book a test</Button>
          </Box>
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr 1fr' }, gap: 1.5, mb: 2 }}>
            {tests.data?.map((t) => (
              <Card key={t.id}><CardContent>
                <Typography fontWeight={600}>{t.name}</Typography>
                <Typography variant="body2" color="text.secondary">{label(t.category)} - results in {t.turnaroundHours}h</Typography>
                <Typography sx={{ mt: 0.5 }}>{inr(t.price)} {t.homeCollection && <Chip size="small" label="Home collection" sx={{ ml: 1 }} />}</Typography>
              </CardContent></Card>
            ))}
          </Box>
        </>
      )}
      {o.type === 'PHARMACY' && <Button component={Link} to={`/pharmacy?pharmacy=${o.id}`} variant="contained" sx={{ mb: 2 }}>Browse medicines</Button>}
      {o.type === 'WELFARE_HUB' && <Button component={Link} to="/adoption" variant="contained" sx={{ mb: 2 }}>See animals for adoption</Button>}
      {!!services.data?.length && (
        <>
          <Typography variant="h6" sx={{ mb: 1 }}>Services</Typography>
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr 1fr' }, gap: 1.5 }}>
            {services.data.map((s) => (
              <Card key={s.id}><CardContent>
                <Typography fontWeight={600}>{s.name}</Typography>
                <Typography variant="body2" color="text.secondary">{label(s.category)} {s.durationMinutes ? `- ${s.durationMinutes} min` : ''}</Typography>
                {s.price != null && <Typography sx={{ mt: 0.5 }}>{inr(s.price)}</Typography>}
              </CardContent></Card>
            ))}
          </Box>
        </>
      )}
    </Box>
  );
}
