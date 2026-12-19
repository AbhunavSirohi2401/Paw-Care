import { Alert, Box, Button, Card, CardContent, Stack, Typography } from '@mui/material';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { api } from '../../services/api';
import { toast } from '../../store/toast';
import PageHeader from '../../components/common/PageHeader';
import StatusChip from '../../components/common/StatusChip';
import EmptyState from '../../components/common/EmptyState';
import { Loading } from '../../components/common/Loading';
import { fmtDateTime, inr } from '../../utils/format';

export default function LabBookingsPage() {
  const qc = useQueryClient();
  const list = useQuery({ queryKey: ['lab-bookings', 'mine'], queryFn: () => api.labBookings() });
  return (
    <Box>
      <PageHeader title="My lab bookings" actions={<Button component={Link} to="/labs" variant="contained">Book a test</Button>} />
      {list.isLoading ? <Loading /> : !list.data?.length ? <EmptyState title="No lab bookings yet" /> : (
        <Stack spacing={1.5}>{list.data.map((b) => (
          <Card key={b.id}><CardContent>
            <Box sx={{ display: 'flex', justifyContent: 'space-between', gap: 1, flexWrap: 'wrap' }}>
              <Box>
                <Typography fontWeight={600}>{b.testName} - {b.petName}</Typography>
                <Typography color="text.secondary">{b.laboratoryName} - {fmtDateTime(b.scheduledAt)} - {inr(b.price)} {b.homeCollection && '- home collection'}</Typography>
              </Box>
              <Stack direction="row" spacing={1} alignItems="center">
                <StatusChip status={b.status} />
                {['BOOKED', 'CONFIRMED'].includes(b.status) && (
                  <Button color="error" onClick={async () => { await api.labBookingStatus(b.id, 'CANCELLED'); toast.success('Cancelled'); qc.invalidateQueries({ queryKey: ['lab-bookings'] }); }}>Cancel</Button>
                )}
              </Stack>
            </Box>
            {b.reportSummary && <Alert severity="success" sx={{ mt: 1.5 }}><b>Report:</b> {b.reportSummary} {b.reportUrl && <a href={b.reportUrl} target="_blank" rel="noopener noreferrer">Open file</a>}</Alert>}
          </CardContent></Card>
        ))}</Stack>
      )}
    </Box>
  );
}
