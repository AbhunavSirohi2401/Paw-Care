import { Alert, Box, Button, Card, CardContent, List, ListItemButton, ListItemText, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import PageHeader from '../../components/common/PageHeader';
import StatusChip from '../../components/common/StatusChip';
import PetAvatar from '../../components/common/PetAvatar';
import { fmtDate, fmtDateTime, timeAgo } from '../../utils/format';

function Stat({ label, value, to }: { label: string; value?: number | string; to: string }) {
  return (
    <Card><CardContent>
      <Typography color="text.secondary" variant="body2">{label}</Typography>
      <Typography variant="h4" fontWeight={800} sx={{ my: 0.5 }}>{value ?? '-'}</Typography>
      <Button component={Link} to={to} size="small" sx={{ px: 0 }}>Open</Button>
    </CardContent></Card>
  );
}

export default function DashboardPage() {
  const { user, hasRole } = useAuth();
  const pets = useQuery({ queryKey: ['pets'], queryFn: api.pets });
  const appts = useQuery({ queryKey: ['appointments', 'owner'], queryFn: () => api.appointments('owner') });
  const reminders = useQuery({ queryKey: ['reminders', 'upcoming'], queryFn: api.upcomingReminders });
  const notes = useQuery({ queryKey: ['notifications'], queryFn: api.notifications });
  const docAppts = useQuery({ queryKey: ['appointments', 'doctor'], queryFn: () => api.appointments('doctor'), enabled: hasRole('DOCTOR') });

  const upcoming = (appts.data ?? []).filter((a) => ['PENDING', 'CONFIRMED', 'RESCHEDULED'].includes(a.status))
    .sort((a, b) => a.startTime.localeCompare(b.startTime));
  const docPending = (docAppts.data ?? []).filter((a) => a.status === 'PENDING').length;
  const docToday = (docAppts.data ?? []).filter((a) => new Date(a.startTime).toDateString() === new Date().toDateString() && a.status !== 'CANCELLED').length;

  return (
    <Box>
      <PageHeader title={`Hello, ${user?.fullName.split(' ')[0]}`} subtitle="Here is what's happening with your pets and work today." />
      {hasRole('DOCTOR') && docPending > 0 && (
        <Alert severity="info" sx={{ mb: 2 }} action={<Button component={Link} to="/doctor/appointments" color="inherit">Review</Button>}>
          You have {docPending} appointment request{docPending > 1 ? 's' : ''} waiting for confirmation.
        </Alert>
      )}
      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr 1fr', md: 'repeat(4, 1fr)' }, gap: 2, mb: 3 }}>
        <Stat label="My pets" value={pets.data?.length} to="/pets" />
        <Stat label="Upcoming appointments" value={upcoming.length} to="/appointments" />
        <Stat label="Due reminders" value={reminders.data?.length} to="/pets" />
        {hasRole('DOCTOR') ? <Stat label="Today's consultations" value={docToday} to="/doctor/appointments" />
          : <Stat label="Unread notifications" value={notes.data?.content.filter((n) => !n.read).length} to="/notifications" />}
      </Box>
      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 2 }}>
        <Card><CardContent>
          <Typography variant="h6">Upcoming appointments</Typography>
          {upcoming.length === 0 ? <Typography color="text.secondary" sx={{ my: 2 }}>No upcoming visits. <Link to="/doctors">Find a vet</Link></Typography> : (
            <List dense>{upcoming.slice(0, 5).map((a) => (
              <ListItemButton key={a.id} component={Link} to="/appointments">
                <ListItemText primary={`${a.petName} with Dr. ${a.doctorName}`} secondary={fmtDateTime(a.startTime)} />
                <StatusChip status={a.status} />
              </ListItemButton>
            ))}</List>
          )}
        </CardContent></Card>
        <Card><CardContent>
          <Typography variant="h6">Vaccination & care reminders</Typography>
          {!reminders.data?.length ? <Typography color="text.secondary" sx={{ my: 2 }}>Nothing due. Great job!</Typography> : (
            <List dense>{reminders.data.slice(0, 5).map(({ reminder: r, petName }) => (
              <ListItemButton key={r.id} component={Link} to={`/pets/${r.petId}`}>
                <ListItemText primary={`${petName}: ${r.title}`} secondary={`Due ${fmtDate(r.dueDate)}`} />
              </ListItemButton>
            ))}</List>
          )}
        </CardContent></Card>
        <Card><CardContent>
          <Typography variant="h6">My pets</Typography>
          {!pets.data?.length ? <Box sx={{ my: 2 }}><Button component={Link} to="/pets" variant="contained">Add your first pet</Button></Box> : (
            <List dense>{pets.data.map((p) => (
              <ListItemButton key={p.id} component={Link} to={`/pets/${p.id}`} sx={{ gap: 2 }}>
                <PetAvatar type={p.animalType} size={36} />
                <ListItemText primary={p.name} secondary={`${p.breed ?? p.animalType}`} />
              </ListItemButton>
            ))}</List>
          )}
        </CardContent></Card>
        <Card><CardContent>
          <Typography variant="h6">Recent notifications</Typography>
          <List dense>{notes.data?.content.slice(0, 5).map((n) => (
            <ListItemButton key={n.id} component={Link} to={n.link ?? '/notifications'}>
              <ListItemText primary={n.title} secondary={`${n.message ?? ''} - ${timeAgo(n.createdAt)}`} slotProps={{ primary: { fontWeight: n.read ? 400 : 700 } }} />
            </ListItemButton>
          ))}</List>
        </CardContent></Card>
      </Box>
    </Box>
  );
}
