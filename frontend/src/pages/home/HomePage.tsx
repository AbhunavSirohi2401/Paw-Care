import { Alert, Box, Button, Card, CardActionArea, CardContent, Chip, Stack, Typography } from '@mui/material';
import MedicalServicesOutlined from '@mui/icons-material/MedicalServicesOutlined';
import LocalHospitalOutlined from '@mui/icons-material/LocalHospitalOutlined';
import ScienceOutlined from '@mui/icons-material/ScienceOutlined';
import LocalPharmacyOutlined from '@mui/icons-material/LocalPharmacyOutlined';
import VolunteerActivismOutlined from '@mui/icons-material/VolunteerActivismOutlined';
import CampaignOutlined from '@mui/icons-material/CampaignOutlined';
import GroupsOutlined from '@mui/icons-material/GroupsOutlined';
import TravelExploreOutlined from '@mui/icons-material/TravelExploreOutlined';
import StorefrontOutlined from '@mui/icons-material/StorefrontOutlined';
import ContentCutOutlined from '@mui/icons-material/ContentCutOutlined';
import MenuBookOutlined from '@mui/icons-material/MenuBookOutlined';
import HealthAndSafetyOutlined from '@mui/icons-material/HealthAndSafetyOutlined';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import PetAvatar from '../../components/common/PetAvatar';
import StatusChip from '../../components/common/StatusChip';
import { age, inr } from '../../utils/format';

const FEATURES = [
  { to: '/doctors', icon: <MedicalServicesOutlined />, title: 'Find a vet', text: 'Verified doctors - clinic, home visit or online.' },
  { to: '/hospitals', icon: <LocalHospitalOutlined />, title: 'Hospitals & emergency', text: 'Search by city, facilities and 24x7 care.' },
  { to: '/labs', icon: <ScienceOutlined />, title: 'Lab tests', text: 'Book diagnostics with home sample collection.' },
  { to: '/pharmacy', icon: <LocalPharmacyOutlined />, title: 'Pharmacy', text: 'Order medicines with prescription checks.' },
  { to: '/pets', icon: <HealthAndSafetyOutlined />, title: 'Health records', text: 'Timeline, prescriptions and vaccine reminders.' },
  { to: '/adoption', icon: <VolunteerActivismOutlined />, title: 'Adopt & foster', text: 'Give a rescued animal a home.' },
  { to: '/disease-alerts', icon: <CampaignOutlined />, title: 'Health alerts', text: 'Reviewed animal disease alerts for your area.' },
  { to: '/lost-found', icon: <TravelExploreOutlined />, title: 'Lost & found', text: 'Reunite pets with their families.' },
  { to: '/community', icon: <GroupsOutlined />, title: 'Communities', text: 'Clubs, tips and local pet parents.' },
  { to: '/services', icon: <ContentCutOutlined />, title: 'Grooming & boarding', text: 'Trusted groomers, trainers and sitters.' },
  { to: '/marketplace', icon: <StorefrontOutlined />, title: 'Marketplace', text: 'Moderated listings from verified sellers.' },
  { to: '/knowledge', icon: <MenuBookOutlined />, title: 'Knowledge centre', text: 'Vet-reviewed care guides.' },
];

export default function HomePage() {
  const user = useAuth((s) => s.user);
  const stats = useQuery({ queryKey: ['public-stats'], queryFn: api.publicStats });
  const hasStats = !stats.data || ['doctors', 'hospitals', 'laboratories', 'adoptable'].some((k) => (stats.data?.[k] ?? 0) > 0);
  const alerts = useQuery({ queryKey: ['alerts', 'active'], queryFn: () => api.alerts('active') });
  const adopt = useQuery({ queryKey: ['adoption', 'home'], queryFn: () => api.adoptionListings({}) });
  const docs = useQuery({ queryKey: ['doctors', 'home'], queryFn: () => api.doctors({ size: 4 }) });

  return (
    <Box>
      <Box sx={{ borderRadius: 4, p: { xs: 3, md: 6 }, mb: 3, color: '#fff', position: 'relative', overflow: 'hidden',
        background: 'linear-gradient(120deg, #0f766e 0%, #0d9488 50%, #6366f1 100%)' }}>
        <Typography variant="overline" sx={{ opacity: 0.85, letterSpacing: 2 }}>One Platform for Every Paw</Typography>
        <Typography variant="h3" fontWeight={800} sx={{ fontSize: { xs: 30, md: 44 }, maxWidth: 720, lineHeight: 1.15 }}>
          Veterinary care, adoption and animal welfare - together in one place.
        </Typography>
        <Typography sx={{ mt: 2, maxWidth: 620, opacity: 0.92, fontSize: 17 }}>
          Book verified vets, keep every health record safe, order medicines, adopt rescued animals and stay informed with reviewed disease alerts.
        </Typography>
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1.5} sx={{ mt: 3 }}>
          <Button component={Link} to="/doctors" size="large" variant="contained" sx={{ bgcolor: '#fff', color: 'primary.dark', '&:hover': { bgcolor: '#f0fdfa' } }}>
            Book a vet
          </Button>
          <Button component={Link} to={user ? '/dashboard' : '/register'} size="large" variant="outlined" sx={{ color: '#fff', borderColor: 'rgba(255,255,255,.7)' }}>
            {user ? 'Go to dashboard' : 'Create free account'}
          </Button>
        </Stack>
        {hasStats ? <Box sx={{ display: 'flex', gap: { xs: 3, md: 6 }, mt: 4, flexWrap: 'wrap' }}>
          {[['doctors', 'Verified vets'], ['hospitals', 'Hospitals'], ['laboratories', 'Labs'], ['adoptable', 'Awaiting adoption']].map(([k, l]) => (
            <Box key={k}>
              <Typography variant="h4" fontWeight={800}>{stats.data?.[k] ?? '-'}</Typography>
              <Typography sx={{ opacity: 0.85 }}>{l}</Typography>
            </Box>
          ))}
        </Box> : (
          <Box sx={{ mt: 4, p: 2, borderRadius: 2, bgcolor: 'rgba(255,255,255,.12)', maxWidth: 640 }}>
            <Typography fontWeight={700}>Now onboarding vets, clinics, labs, pharmacies and shelters</Typography>
            <Typography sx={{ opacity: 0.9, mt: 0.5 }}>Are you a veterinary professional or animal welfare organisation? Register free - listings go live after verification.</Typography>
            <Button component={Link} to="/register" variant="contained" sx={{ mt: 1.5, bgcolor: '#fff', color: 'primary.dark', '&:hover': { bgcolor: '#f0fdfa' } }}>Register your practice</Button>
          </Box>
        )}
      </Box>

      {!!alerts.data?.length && (
        <Alert severity={alerts.data.some((a) => a.severity === 'HIGH') ? 'error' : 'warning'} icon={<CampaignOutlined />} sx={{ mb: 3 }}
          action={<Button component={Link} to="/disease-alerts" color="inherit" size="small">View alerts</Button>}>
          <strong>{alerts.data.length} active animal health alert{alerts.data.length > 1 ? 's' : ''}.</strong>{' '}
          {alerts.data[0].diseaseName} - {alerts.data[0].regionLabel ?? alerts.data[0].state} ({alerts.data[0].status.toLowerCase()})
        </Alert>
      )}

      <Typography variant="h6" sx={{ mb: 1.5 }}>Everything your pet needs</Typography>
      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr 1fr', md: 'repeat(4, 1fr)' }, gap: 2, mb: 4 }}>
        {FEATURES.map((f) => (
          <Card key={f.to}>
            <CardActionArea component={Link} to={f.to} sx={{ height: '100%' }}>
              <CardContent>
                <Box sx={{ color: 'primary.main', mb: 1 }}>{f.icon}</Box>
                <Typography fontWeight={600}>{f.title}</Typography>
                <Typography variant="body2" color="text.secondary">{f.text}</Typography>
              </CardContent>
            </CardActionArea>
          </Card>
        ))}
      </Box>

      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 3 }}>
        <Box>
          <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 1.5 }}>
            <Typography variant="h6">Top rated vets</Typography>
            <Button component={Link} to="/doctors">See all</Button>
          </Box>
          <Stack spacing={1.5}>
            {docs.data?.content.map(({ doctor: d, hospitalName }) => (
              <Card key={d.id}>
                <CardActionArea component={Link} to={`/doctors/${d.id}`}>
                  <CardContent sx={{ display: 'flex', justifyContent: 'space-between', gap: 2 }}>
                    <Box>
                      <Typography fontWeight={600}>Dr. {d.fullName}</Typography>
                      <Typography variant="body2" color="text.secondary">{d.specialization} - {hospitalName ?? d.city}</Typography>
                    </Box>
                    <Box sx={{ textAlign: 'right' }}>
                      <Chip size="small" color="success" label={`${Number(d.rating).toFixed(1)} / 5`} />
                      <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>from {inr(d.clinicFee)}</Typography>
                    </Box>
                  </CardContent>
                </CardActionArea>
              </Card>
            ))}
          </Stack>
        </Box>
        <Box>
          <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 1.5 }}>
            <Typography variant="h6">Waiting for a home</Typography>
            <Button component={Link} to="/adoption">See all</Button>
          </Box>
          <Stack spacing={1.5}>
            {adopt.data?.slice(0, 4).map((a) => (
              <Card key={a.id}>
                <CardActionArea component={Link} to={`/adoption?open=${a.id}`}>
                  <CardContent sx={{ display: 'flex', gap: 2, alignItems: 'center' }}>
                    <PetAvatar type={a.animalType} />
                    <Box sx={{ flexGrow: 1 }}>
                      <Typography fontWeight={600}>{a.name}</Typography>
                      <Typography variant="body2" color="text.secondary">{a.breed} - {age(undefined, a.ageMonths)} - {a.city}</Typography>
                    </Box>
                    <StatusChip status={a.kind === 'FOSTER' ? 'FOSTER' : a.status} />
                  </CardContent>
                </CardActionArea>
              </Card>
            ))}
          </Stack>
        </Box>
      </Box>
      <Typography variant="body2" color="text.secondary" sx={{ mt: 5, textAlign: 'center' }}>
        PawCare helps you find and coordinate care. It is not a substitute for advice from a qualified veterinarian. For emergencies, contact the nearest 24x7 hospital directly.
      </Typography>
      <Typography variant="body2" sx={{ mt: 1, textAlign: 'center' }}>
        <Link to="/terms">Terms of Use</Link> - <Link to="/privacy">Privacy Policy</Link>
      </Typography>
    </Box>
  );
}
