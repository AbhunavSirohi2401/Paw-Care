import { Box, Button, Card, CardContent, Stack, Typography } from '@mui/material';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from '../../services/api';
import { toast } from '../../store/toast';
import PageHeader from '../../components/common/PageHeader';
import StatusChip from '../../components/common/StatusChip';
import EmptyState from '../../components/common/EmptyState';
import { Loading } from '../../components/common/Loading';
import { fmtDate } from '../../utils/format';

export default function MyApplicationsPage() {
  const qc = useQueryClient();
  const list = useQuery({ queryKey: ['applications', 'mine'], queryFn: () => api.applications() });
  return (
    <Box>
      <PageHeader title="My adoption applications" />
      {list.isLoading ? <Loading /> : !list.data?.length ? <EmptyState title="No applications yet" /> : (
        <Stack spacing={1.5}>{list.data.map((a) => (
          <Card key={a.id}><CardContent sx={{ display: 'flex', gap: 2, alignItems: 'center', flexWrap: 'wrap' }}>
            <Box sx={{ flexGrow: 1 }}>
              <Typography fontWeight={600}>{a.listingName}</Typography>
              <Typography variant="body2" color="text.secondary">Applied {fmtDate(a.createdAt)} {a.orgNotes ? `- Shelter note: ${a.orgNotes}` : ''}</Typography>
            </Box>
            <StatusChip status={a.status} />
            {['SUBMITTED', 'UNDER_REVIEW', 'INTERVIEW_SCHEDULED'].includes(a.status) && (
              <Button color="error" onClick={async () => { await api.updateApplication(a.id, { status: 'WITHDRAWN' }); toast.success('Withdrawn'); qc.invalidateQueries({ queryKey: ['applications'] }); }}>Withdraw</Button>
            )}
          </CardContent></Card>
        ))}</Stack>
      )}
    </Box>
  );
}
