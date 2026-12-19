import { Alert, Box, Button, Card, CardContent, Stack, Typography } from '@mui/material';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { api } from '../../services/api';
import { useAuth } from '../../store/auth';
import { toast } from '../../store/toast';
import type { Listing } from '../../types';
import PageHeader from '../../components/common/PageHeader';
import StatusChip from '../../components/common/StatusChip';
import EmptyState from '../../components/common/EmptyState';
import { Loading } from '../../components/common/Loading';
import FormDialog from '../../components/forms/FormDialog';
import { inr, label } from '../../utils/format';
import { LISTING_FIELDS } from './listingFields';

export default function MyListingsPage() {
  const qc = useQueryClient();
  const user = useAuth((s) => s.user);
  const [edit, setEdit] = useState<Listing | 'new' | null>(null);
  const list = useQuery({ queryKey: ['listings', 'mine'], queryFn: api.myListings });
  const refresh = () => qc.invalidateQueries({ queryKey: ['listings'] });
  return (
    <Box>
      <PageHeader title="My marketplace listings" actions={<Button variant="contained" onClick={() => setEdit('new')}>New listing</Button>} />
      <Alert severity="info" sx={{ mb: 2 }}>Listings are reviewed before publishing. Wild or protected species, and puppies or kittens under 2 months, cannot be listed. Any edit sends the listing back for review.</Alert>
      {list.isLoading ? <Loading /> : !list.data?.length ? <EmptyState title="No listings yet" /> : (
        <Stack spacing={1.5}>{list.data.map((l) => (
          <Card key={l.id}><CardContent sx={{ display: 'flex', gap: 2, flexWrap: 'wrap', alignItems: 'center' }}>
            <Box sx={{ flexGrow: 1, minWidth: 220 }}>
              <Typography fontWeight={600}>{l.title}</Typography>
              <Typography color="text.secondary">{label(l.animalType)} - {l.breed} - {l.city} - {l.price ? inr(l.price) : 'Free'}</Typography>
              {l.moderationNotes && <Typography variant="body2" color="warning.main">Moderator: {l.moderationNotes}</Typography>}
            </Box>
            <StatusChip status={l.status} />
            {!['SOLD', 'REHOMED', 'SUSPENDED'].includes(l.status) && <Button onClick={() => setEdit(l)}>Edit</Button>}
            {l.status === 'APPROVED' && <Button onClick={async () => { await api.listingStatus(l.id, 'SOLD'); refresh(); toast.success('Marked sold'); }}>Mark sold</Button>}
          </CardContent></Card>
        ))}</Stack>
      )}
      <FormDialog open={!!edit} title={edit === 'new' ? 'New listing' : 'Edit listing'} fields={LISTING_FIELDS} onClose={() => setEdit(null)}
        submitText="Save"
        initial={edit && edit !== 'new' ? (edit as unknown as Record<string, unknown>) : { animalType: 'DOG', city: user?.city, contactPhone: user?.phone }}
        onSubmit={async (v) => {
          if (edit === 'new') await api.createListing(v); else await api.updateListing((edit as Listing).id, v);
          refresh();
          toast.success(v.saveAsDraft ? 'Saved as draft' : 'Submitted for review');
        }} />
    </Box>
  );
}
