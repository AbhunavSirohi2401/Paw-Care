import { Box, Button, Card, CardActionArea, CardContent, Chip, Typography } from '@mui/material';
import Add from '@mui/icons-material/Add';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../../services/api';
import PageHeader from '../../components/common/PageHeader';
import PetAvatar from '../../components/common/PetAvatar';
import EmptyState from '../../components/common/EmptyState';
import ErrorAlert from '../../components/common/ErrorAlert';
import { Loading } from '../../components/common/Loading';
import FormDialog from '../../components/forms/FormDialog';
import { toast } from '../../store/toast';
import { age, label } from '../../utils/format';
import { PET_FIELDS } from './petFields';

export default function PetsPage() {
  const qc = useQueryClient();
  const [open, setOpen] = useState(false);
  const pets = useQuery({ queryKey: ['pets'], queryFn: api.pets });
  const create = useMutation({ mutationFn: api.createPet, onSuccess: () => { qc.invalidateQueries({ queryKey: ['pets'] }); toast.success('Pet added'); } });

  return (
    <Box>
      <PageHeader title="My Pets" subtitle="Profiles, health records, prescriptions and reminders in one place."
        actions={<Button variant="contained" startIcon={<Add />} onClick={() => setOpen(true)}>Add pet</Button>} />
      <ErrorAlert error={pets.error} />
      {pets.isLoading ? <Loading /> : !pets.data?.length ? (
        <EmptyState title="No pets yet" description="Add your pet to book appointments and keep their health records."
          action={<Button variant="contained" onClick={() => setOpen(true)}>Add your first pet</Button>} />
      ) : (
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', lg: 'repeat(3, 1fr)' }, gap: 2 }}>
          {pets.data.map((p) => (
            <Card key={p.id}>
              <CardActionArea component={Link} to={`/pets/${p.id}`}>
                <CardContent sx={{ display: 'flex', gap: 2 }}>
                  <PetAvatar type={p.animalType} size={56} />
                  <Box sx={{ minWidth: 0 }}>
                    <Typography variant="h6">{p.name}</Typography>
                    <Typography color="text.secondary">{p.breed ?? label(p.animalType)} {p.gender ? `- ${label(p.gender)}` : ''}</Typography>
                    <Box sx={{ display: 'flex', gap: 1, mt: 1, flexWrap: 'wrap' }}>
                      {p.dateOfBirth && <Chip size="small" label={age(p.dateOfBirth)} />}
                      {p.weightKg && <Chip size="small" label={`${p.weightKg} kg`} />}
                      {p.allergies && <Chip size="small" color="warning" label="Allergies" />}
                    </Box>
                  </Box>
                </CardContent>
              </CardActionArea>
            </Card>
          ))}
        </Box>
      )}
      <FormDialog open={open} title="Add a pet" fields={PET_FIELDS} initial={{ animalType: 'DOG' }} onClose={() => setOpen(false)}
        onSubmit={(v) => create.mutateAsync(v)} />
    </Box>
  );
}
