import {
  Alert, Avatar, Box, Button, Card, CardContent, Chip, Divider, MenuItem, Rating, Stack, TextField, ToggleButton,
  ToggleButtonGroup, Typography,
} from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import { toast } from '../../store/toast';
import ErrorAlert from '../../components/common/ErrorAlert';
import { PageLoader } from '../../components/common/Loading';
import { fmtDate, fmtDateTime, inr, isoDay, label, timeAgo } from '../../utils/format';

export default function DoctorDetailPage() {
  const { id = '' } = useParams();
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const qc = useQueryClient();
  const user = useAuth((s) => s.user);
  const doc = useQuery({ queryKey: ['doctor', id], queryFn: () => api.doctor(id) });
  const reviews = useQuery({ queryKey: ['reviews', id], queryFn: () => api.doctorReviews(id) });
  const pets = useQuery({ queryKey: ['pets'], queryFn: api.pets, enabled: !!user });
  const d = doc.data?.doctor;

  const [type, setType] = useState('');
  const [day, setDay] = useState(isoDay(1));
  const [slot, setSlot] = useState('');
  const [petId, setPetId] = useState(params.get('pet') ?? '');
  const [reason, setReason] = useState('');
  useEffect(() => { if (d && !type) setType(d.consultationTypes[0]); }, [d, type]);
  useEffect(() => { if (!petId && pets.data?.length) setPetId(pets.data[0].id); }, [pets.data, petId]);

  const days = useMemo(() => Array.from({ length: 14 }, (_, i) => isoDay(i)), []);
  const slots = useQuery({ queryKey: ['slots', id, day, type], queryFn: () => api.slots(id, day, type), enabled: !!type });

  const book = useMutation({
    mutationFn: () => api.book({ petId, doctorId: id, startTime: slot, consultationType: type, reason }),
    onSuccess: (a) => {
      toast.success(`Requested ${fmtDateTime(a.startTime)}. The doctor will confirm shortly.`);
      qc.invalidateQueries({ queryKey: ['appointments'] });
      navigate('/appointments');
    },
    onError: (e) => { toast.error(e); qc.invalidateQueries({ queryKey: ['slots', id] }); setSlot(''); },
  });

  if (doc.isLoading) return <PageLoader />;
  if (!d) return <ErrorAlert error={doc.error ?? 'Doctor not found'} />;
  const fee = type === 'HOME_VISIT' ? d.homeVisitFee : type === 'ONLINE' ? d.onlineFee : d.clinicFee;

  return (
    <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1.2fr' }, gap: 2, alignItems: 'start' }}>
      <Card>
        <CardContent>
          <Box sx={{ display: 'flex', gap: 2, alignItems: 'center' }}>
            <Avatar sx={{ width: 72, height: 72, bgcolor: 'primary.light', fontSize: 26 }}>{d.fullName.split(' ').map((x) => x[0]).slice(0, 2).join('')}</Avatar>
            <Box>
              <Typography variant="h5">Dr. {d.fullName}</Typography>
              <Typography color="text.secondary">{d.specialization}</Typography>
              <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                <Rating value={Number(d.rating)} precision={0.1} readOnly size="small" />
                <Typography variant="body2">{Number(d.rating).toFixed(1)} ({d.ratingCount})</Typography>
              </Box>
            </Box>
          </Box>
          {d.verificationStatus === 'VERIFIED' && <Chip color="success" size="small" label="PawCare verified" sx={{ mt: 2 }} />}
          <Typography sx={{ mt: 2 }}>{d.bio}</Typography>
          <Divider sx={{ my: 2 }} />
          <Stack spacing={1}>
            <Typography><b>Qualification:</b> {d.qualification}</Typography>
            <Typography><b>Registration:</b> {d.registrationNumber}</Typography>
            <Typography><b>Experience:</b> {d.experienceYears} years</Typography>
            <Typography><b>Practice:</b> {doc.data?.hospitalName ? <Link to={`/organizations/${d.hospitalId}`}>{doc.data.hospitalName}</Link> : 'Independent'}, {d.city}</Typography>
            <Typography><b>Languages:</b> {d.languages.join(', ')}</Typography>
            <Typography><b>Fees:</b> Clinic {inr(d.clinicFee)}{d.consultationTypes.includes('HOME_VISIT') && ` - Home visit ${inr(d.homeVisitFee)}`}{d.consultationTypes.includes('ONLINE') && ` - Online ${inr(d.onlineFee)}`}</Typography>
          </Stack>
          <Divider sx={{ my: 2 }} />
          <Typography variant="h6" sx={{ mb: 1 }}>Reviews from verified visits</Typography>
          {!reviews.data?.length ? <Typography color="text.secondary">No reviews yet.</Typography> : reviews.data.slice(0, 5).map((r) => (
            <Box key={r.id} sx={{ mb: 1.5 }}>
              <Box sx={{ display: 'flex', gap: 1, alignItems: 'center' }}><Rating value={r.rating} readOnly size="small" /><Typography variant="body2" color="text.secondary">{r.authorName} - {timeAgo(r.createdAt)}</Typography></Box>
              {r.comment && <Typography variant="body2">{r.comment}</Typography>}
            </Box>
          ))}
        </CardContent>
      </Card>

      <Card>
        <CardContent>
          <Typography variant="h6" sx={{ mb: 2 }}>Book an appointment</Typography>
          {!user ? (
            <Alert severity="info" action={<Button component={Link} to={`/login?next=/doctors/${id}`}>Log in</Button>}>Log in to book an appointment.</Alert>
          ) : !pets.data?.length ? (
            <Alert severity="info" action={<Button component={Link} to="/pets">Add pet</Button>}>Add your pet first to book.</Alert>
          ) : (
            <Stack spacing={2}>
              <TextField select label="Pet" value={petId} onChange={(e) => setPetId(e.target.value)}>
                {pets.data.map((p) => <MenuItem key={p.id} value={p.id}>{p.name} ({label(p.animalType)})</MenuItem>)}
              </TextField>
              <ToggleButtonGroup exclusive color="primary" value={type} onChange={(_, v) => { if (v) { setType(v); setSlot(''); } }} size="small">
                {d.consultationTypes.map((t) => <ToggleButton key={t} value={t}>{label(t)}</ToggleButton>)}
              </ToggleButtonGroup>
              <Box sx={{ display: 'flex', gap: 1, overflowX: 'auto', pb: 1 }}>
                {days.map((x) => {
                  const dt = new Date(x + 'T00:00:00');
                  return (
                    <Button key={x} variant={x === day ? 'contained' : 'outlined'} onClick={() => { setDay(x); setSlot(''); }}
                      sx={{ minWidth: 64, flexDirection: 'column', lineHeight: 1.2, py: 1 }}>
                      <span style={{ fontSize: 12 }}>{dt.toLocaleDateString('en-IN', { weekday: 'short' })}</span>
                      <span style={{ fontSize: 18, fontWeight: 700 }}>{dt.getDate()}</span>
                    </Button>
                  );
                })}
              </Box>
              <Box>
                <Typography variant="body2" color="text.secondary" sx={{ mb: 1 }}>Available slots on {fmtDate(day)}</Typography>
                {slots.isLoading ? <Typography>Loading slots...</Typography> : !slots.data?.length ? (
                  <Alert severity="warning">No free slots this day. Try another date or consultation type.</Alert>
                ) : (
                  <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(92px, 1fr))', gap: 1 }}>
                    {slots.data.map((s) => (
                      <Button key={s.start} size="small" variant={slot === s.start ? 'contained' : 'outlined'} onClick={() => setSlot(s.start)}>
                        {new Date(s.start).toLocaleTimeString('en-IN', { timeZone: 'Asia/Kolkata', hour: 'numeric', minute: '2-digit' })}
                      </Button>
                    ))}
                  </Box>
                )}
              </Box>
              <TextField label="Reason for visit" multiline minRows={2} value={reason} onChange={(e) => setReason(e.target.value)} />
              <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <Typography>Fee: <b>{inr(fee)}</b> <Typography component="span" variant="body2" color="text.secondary">(pay at clinic)</Typography></Typography>
                <Button variant="contained" size="large" disabled={!slot || !petId || book.isPending} onClick={() => book.mutate()}>
                  {book.isPending ? 'Booking...' : 'Confirm booking'}
                </Button>
              </Box>
            </Stack>
          )}
        </CardContent>
      </Card>
    </Box>
  );
}
