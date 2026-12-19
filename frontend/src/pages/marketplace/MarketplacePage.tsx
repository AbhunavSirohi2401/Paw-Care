import {
  Alert, Box, Button, Card, CardActionArea, CardContent, Chip, Dialog, DialogActions, DialogContent, DialogTitle, IconButton,
  MenuItem, Stack, TextField, Typography,
} from '@mui/material';
import Favorite from '@mui/icons-material/Favorite';
import FavoriteBorder from '@mui/icons-material/FavoriteBorder';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import { toast } from '../../store/toast';
import type { Listing } from '../../types';
import PageHeader from '../../components/common/PageHeader';
import PetAvatar from '../../components/common/PetAvatar';
import EmptyState from '../../components/common/EmptyState';
import { Loading } from '../../components/common/Loading';
import ConfirmDialog from '../../components/common/ConfirmDialog';
import { MARKET_TYPES, age, inr, label } from '../../utils/format';

export default function MarketplacePage() {
  const qc = useQueryClient();
  const navigate = useNavigate();
  const { user, hasRole } = useAuth();
  const [f, setF] = useState({ animalType: '', city: '', q: '' });
  const [open, setOpen] = useState<Listing | null>(null);
  const [report, setReport] = useState(false);
  const list = useQuery({ queryKey: ['listings', f], queryFn: () => api.listings(f) });

  const fav = async (id: string) => {
    if (!user) return navigate('/login?next=/marketplace');
    await api.toggleFavorite(id);
    qc.invalidateQueries({ queryKey: ['listings'] });
  };

  return (
    <Box>
      <PageHeader title="Pet marketplace" subtitle="Every listing is reviewed by PawCare before it goes live. Wild and protected species are not allowed."
        actions={hasRole('SELLER') && <Button component={Link} to="/marketplace/mine" variant="contained">My listings</Button>} />
      <Alert severity="info" sx={{ mb: 2 }}>Considering a pet? <Link to="/adoption">Adopting a rescued animal</Link> gives a homeless pet a second chance.</Alert>
      <Card sx={{ mb: 2 }}><CardContent sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '2fr 1fr 1fr' }, gap: 1.5 }}>
        <TextField label="Search" value={f.q} onChange={(e) => setF({ ...f, q: e.target.value })} />
        <TextField select label="Animal" value={f.animalType} onChange={(e) => setF({ ...f, animalType: e.target.value })}>
          <MenuItem value="">Any</MenuItem>{MARKET_TYPES.map((t) => <MenuItem key={t} value={t}>{label(t)}</MenuItem>)}
        </TextField>
        <TextField label="City" value={f.city} onChange={(e) => setF({ ...f, city: e.target.value })} />
      </CardContent></Card>
      {list.isLoading ? <Loading rows={6} /> : !list.data?.length ? <EmptyState title="No listings found" /> : (
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', lg: 'repeat(3, 1fr)' }, gap: 2 }}>
          {list.data.map(({ listing: l, favorite }) => (
            <Card key={l.id} sx={{ position: 'relative' }}>
              <IconButton sx={{ position: 'absolute', right: 8, top: 8, zIndex: 1 }} onClick={() => fav(l.id)} aria-label="Save">
                {favorite ? <Favorite color="error" /> : <FavoriteBorder />}
              </IconButton>
              <CardActionArea onClick={() => setOpen(l)}><CardContent>
                <PetAvatar type={l.animalType} size={52} />
                <Typography fontWeight={600} sx={{ mt: 1.5, pr: 4 }}>{l.title}</Typography>
                <Typography variant="body2" color="text.secondary">{l.breed} - {age(undefined, l.ageMonths)} - {l.city}</Typography>
                <Stack direction="row" spacing={1} sx={{ mt: 1, alignItems: 'center' }}>
                  <Typography variant="h6">{l.price ? inr(l.price) : 'Free / rehoming'}</Typography>
                  {l.vaccinated && <Chip size="small" color="success" label="Vaccinated" />}
                </Stack>
              </CardContent></CardActionArea>
            </Card>
          ))}
        </Box>
      )}
      <Dialog open={!!open} onClose={() => setOpen(null)} fullWidth maxWidth="sm">
        {open && <>
          <DialogTitle>{open.title}</DialogTitle>
          <DialogContent dividers>
            <Stack spacing={1}>
              <Typography><b>Animal:</b> {label(open.animalType)} - {open.breed} - {age(undefined, open.ageMonths)} - {label(open.gender)}</Typography>
              <Typography><b>Health:</b> {open.healthInfo}</Typography>
              <Typography>{open.description}</Typography>
              <Typography><b>Seller:</b> {open.sellerName}, {open.city}</Typography>
              <Typography variant="h6">{open.price ? inr(open.price) : 'Free / rehoming'}</Typography>
            </Stack>
            <Alert severity="warning" sx={{ mt: 2 }}>Meet the animal in person, ask for veterinary records, and never pay in advance to unknown sellers.</Alert>
          </DialogContent>
          <DialogActions>
            <Button color="error" onClick={() => (user ? setReport(true) : navigate('/login?next=/marketplace'))}>Report listing</Button>
            {open.contactPhone && <Button variant="contained" href={`tel:${open.contactPhone}`}>Contact seller</Button>}
          </DialogActions>
        </>}
      </Dialog>
      <ConfirmDialog open={report} title="Report this listing" withReason confirmText="Report" danger onClose={() => setReport(false)}
        onConfirm={async (reason) => {
          try { toast.success((await api.reportListing(open!.id, reason || 'Suspicious listing')).message); } catch (e) { toast.error(e); }
          setReport(false);
        }} />
    </Box>
  );
}
